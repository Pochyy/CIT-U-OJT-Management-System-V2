package com.citu.ojt.application.service;

import com.citu.ojt.application.api.ApplicationCreateRequest;
import com.citu.ojt.application.api.ApplicationResponse;
import com.citu.ojt.application.api.StudentApplicationResponse;
import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.internship.domain.InternshipStatus;
import com.citu.ojt.internship.repository.InternshipRepository;
import com.citu.ojt.notification.service.NotificationService;
import com.citu.ojt.placement.service.PlacementService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final InternshipRepository internshipRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final PlacementService placementService;
    private final AuditService auditService;
    private final Clock clock;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            InternshipRepository internshipRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            PlacementService placementService,
            AuditService auditService,
            Clock clock
    ) {
        this.applicationRepository = applicationRepository;
        this.internshipRepository = internshipRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.placementService = placementService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public StudentApplicationResponse apply(Long studentUserId, ApplicationCreateRequest request) {
        StudentProfile student = requireStudent(studentUserId);
        if (!"VERIFIED".equals(student.getVerificationStatus())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "STUDENT_NOT_VERIFIED",
                    "Your OJT requirements must be verified before applying.");
        }

        Internship internship = internshipRepository.findById(request.internshipId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "INTERNSHIP_NOT_FOUND",
                        "Internship posting was not found."));

        if (internship.getStatus() != InternshipStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "INTERNSHIP_NOT_OPEN",
                    "This internship is not accepting applications.");
        }
        if (internship.getDeadline().isBefore(LocalDate.now(clock))) {
            throw new ApiException(HttpStatus.CONFLICT, "DEADLINE_PASSED",
                    "The application deadline has passed.");
        }
        if (applicationRepository.existsByStudent_IdAndInternship_Id(student.getId(), internship.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_APPLIED",
                    "You have already applied to this internship.");
        }

        Application application = new Application();
        application.setStudent(student);
        application.setInternship(internship);
        application.setStatus(ApplicationStatus.SUBMITTED);
        application.setAppliedAt(LocalDateTime.now(clock));
        application.setCoverLetter(trimToNull(request.coverLetter()));

        try {
            application = applicationRepository.save(application);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_APPLIED",
                    "You have already applied to this internship.");
        }

        notificationService.create(
                internship.getCompany().getUser().getId(),
                "NEW_APPLICANT",
                "New applicant for " + internship.getPositionTitle(),
                fullName(student) + " (" + student.getStudentNumber() + ") submitted an application.",
                "APPLICATION",
                application.getId()
        );

        auditService.record(studentUserId, "APPLICATION_SUBMIT", "APPLICATION", application.getId(),
                null, Map.of("internshipId", internship.getId(), "status", application.getStatus().name()));

        return StudentApplicationResponse.from(application);
    }

    @Transactional(readOnly = true)
    public List<StudentApplicationResponse> listForStudent(Long studentUserId) {
        StudentProfile student = requireStudent(studentUserId);
        return applicationRepository.findByStudent_IdOrderByAppliedAtDesc(student.getId()).stream()
                .map(StudentApplicationResponse::from)
                .toList();
    }

    @Transactional
    public StudentApplicationResponse withdraw(Long studentUserId, Long applicationId) {
        StudentProfile student = requireStudent(studentUserId);
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> notFound());

        if (!application.getStudent().getId().equals(student.getId())) {
            throw forbidden();
        }
        if (application.getStatus() != ApplicationStatus.SUBMITTED
                && application.getStatus() != ApplicationStatus.SHORTLISTED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_APPLICATION_TRANSITION",
                    "Only submitted or shortlisted applications can be withdrawn.");
        }

        ApplicationStatus previous = application.getStatus();
        application.setStatus(ApplicationStatus.WITHDRAWN);
        application.setDecidedAt(LocalDateTime.now(clock));
        application.setNotes("Withdrawn by student.");
        application = applicationRepository.save(application);

        notificationService.create(
                application.getInternship().getCompany().getUser().getId(),
                "APPLICATION_WITHDRAWN",
                "Application withdrawn",
                fullName(student) + " withdrew their application for "
                        + application.getInternship().getPositionTitle() + ".",
                "APPLICATION",
                application.getId()
        );

        auditService.record(studentUserId, "APPLICATION_WITHDRAW", "APPLICATION", application.getId(),
                Map.of("status", previous.name()), Map.of("status", application.getStatus().name()));

        return StudentApplicationResponse.from(application);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listForCompany(Long companyUserId, ApplicationStatus status) {
        CompanyProfile company = requireCompany(companyUserId);
        List<Application> applications = status == null
                ? applicationRepository.findByInternship_Company_IdOrderByAppliedAtDesc(company.getId())
                : applicationRepository.findByInternship_Company_IdAndStatusOrderByAppliedAtDesc(
                        company.getId(), status);
        return applications.stream().map(ApplicationResponse::from).toList();
    }

    @Transactional
    public ApplicationResponse decide(
            Long companyUserId,
            Long applicationId,
            ApplicationStatus decision,
            String notes
    ) {
        CompanyProfile company = requireCompany(companyUserId);
        Application application = applicationRepository.findWithDetailsById(applicationId)
                .orElseThrow(this::notFound);

        if (!application.getInternship().getCompany().getId().equals(company.getId())) {
            throw forbidden();
        }
        if (decision != ApplicationStatus.SHORTLISTED
                && decision != ApplicationStatus.ACCEPTED
                && decision != ApplicationStatus.REJECTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DECISION",
                    "Decision must be SHORTLISTED, ACCEPTED, or REJECTED.");
        }

        Internship internship = internshipRepository.findByIdForUpdate(application.getInternship().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "INTERNSHIP_NOT_FOUND",
                        "Internship posting was not found."));
        StudentProfile student = studentProfileRepository.findByIdForUpdate(application.getStudent().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND",
                        "Student profile was not found."));

        ApplicationStatus current = application.getStatus();
        assertTransition(current, decision);

        if (decision == ApplicationStatus.ACCEPTED) {
            assertMoaValid(company);
            if (internship.getAcceptedCount() >= internship.getTotalSlots()) {
                throw new ApiException(HttpStatus.CONFLICT, "INTERNSHIP_FULL",
                        "All slots for this internship have been filled.");
            }
            if (applicationRepository.existsByStudent_IdAndStatus(
                    student.getId(), ApplicationStatus.ACCEPTED)) {
                throw new ApiException(HttpStatus.CONFLICT, "STUDENT_ALREADY_ACCEPTED",
                        "This student already has an accepted internship.");
            }

            internship.setAcceptedCount(internship.getAcceptedCount() + 1);
            internshipRepository.save(internship);
        }

        application.setStatus(decision);
        application.setNotes(trimToNull(notes));
        application.setDecidedAt(LocalDateTime.now(clock));
        application.setDecidedBy(userRepository.getReferenceById(companyUserId));
        application = applicationRepository.save(application);

        if (decision == ApplicationStatus.ACCEPTED) {
            placementService.ensureForAcceptedApplication(application, companyUserId);
        }

        notificationService.create(
                student.getUser().getId(),
                "APPLICATION_STATUS",
                "Application " + decision.name().toLowerCase(),
                "Your application for " + internship.getPositionTitle() + " is now "
                        + decision.name().toLowerCase() + ".",
                "APPLICATION",
                application.getId()
        );

        auditService.record(companyUserId, "APPLICATION_DECISION", "APPLICATION", application.getId(),
                Map.of("status", current.name()), Map.of("status", decision.name()));

        return ApplicationResponse.from(application);
    }

    private void assertTransition(ApplicationStatus current, ApplicationStatus next) {
        boolean allowed = switch (current) {
            case SUBMITTED -> next == ApplicationStatus.SHORTLISTED || next == ApplicationStatus.REJECTED;
            case SHORTLISTED -> next == ApplicationStatus.ACCEPTED || next == ApplicationStatus.REJECTED;
            default -> false;
        };

        if (!allowed) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_APPLICATION_TRANSITION",
                    "Cannot move an application from " + current + " to " + next + ".");
        }
    }

    private void assertMoaValid(CompanyProfile company) {
        LocalDate today = LocalDate.now(clock);
        if (company.getMoaValidFrom() != null && company.getMoaValidFrom().isAfter(today)) {
            throw new ApiException(HttpStatus.CONFLICT, "COMPANY_MOA_NOT_ACTIVE",
                    "This company's MOA is not active yet.");
        }
        if (company.getMoaValidUntil() != null && company.getMoaValidUntil().isBefore(today)) {
            throw new ApiException(HttpStatus.CONFLICT, "COMPANY_MOA_EXPIRED",
                    "This company's MOA has expired. The coordinator must renew it before acceptance.");
        }
    }

    private StudentProfile requireStudent(Long userId) {
        return studentProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND",
                        "Student profile was not found."));
    }

    private CompanyProfile requireCompany(Long userId) {
        return companyProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COMPANY_NOT_FOUND",
                        "Company profile was not found."));
    }

    private String fullName(StudentProfile student) {
        String name = ((student.getUser().getFirstName() == null ? "" : student.getUser().getFirstName()) + " "
                + (student.getUser().getLastName() == null ? "" : student.getUser().getLastName())).trim();
        return name.isBlank() ? "A student" : name;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found.");
    }

    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this application.");
    }
}
