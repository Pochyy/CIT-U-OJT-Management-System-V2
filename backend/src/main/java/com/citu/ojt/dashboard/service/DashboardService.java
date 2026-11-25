package com.citu.ojt.dashboard.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.api.StudentAttendanceSummary;
import com.citu.ojt.attendance.service.AttendanceService;
import com.citu.ojt.audit.AuditQueryService;
import com.citu.ojt.certificate.repository.CertificateRepository;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.dashboard.api.CompanyDashboardResponse;
import com.citu.ojt.dashboard.api.CoordinatorDashboardResponse;
import com.citu.ojt.dashboard.api.StudentDashboardResponse;
import com.citu.ojt.document.api.DocumentView;
import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.domain.DocumentStatus;
import com.citu.ojt.document.repository.DocumentRepository;
import com.citu.ojt.document.service.DocumentService;
import com.citu.ojt.enrollment.api.EnrollmentResponse;
import com.citu.ojt.enrollment.domain.EnrollmentStatus;
import com.citu.ojt.enrollment.repository.OjtEnrollmentRepository;
import com.citu.ojt.enrollment.service.EnrollmentService;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.internship.domain.InternshipStatus;
import com.citu.ojt.internship.repository.InternshipRepository;
import com.citu.ojt.notification.repository.NotificationRepository;
import com.citu.ojt.placement.api.PlacementResponse;
import com.citu.ojt.placement.domain.PlacementStatus;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.placement.service.PlacementService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.supervisor.repository.CompanySupervisorRepository;
import com.citu.ojt.term.domain.AcademicTerm;
import com.citu.ojt.term.repository.AcademicTermRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final InternshipRepository internshipRepository;
    private final CertificateRepository certificateRepository;
    private final DocumentRepository documentRepository;
    private final NotificationRepository notificationRepository;
    private final DocumentService documentService;
    private final AttendanceService attendanceService;
    private final EnrollmentService enrollmentService;
    private final PlacementService placementService;
    private final OjtEnrollmentRepository enrollmentRepository;
    private final PlacementRepository placementRepository;
    private final CompanySupervisorRepository supervisorRepository;
    private final AcademicTermRepository termRepository;
    private final AuditQueryService auditQueryService;

    public DashboardService(
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            UserRepository userRepository,
            ApplicationRepository applicationRepository,
            InternshipRepository internshipRepository,
            CertificateRepository certificateRepository,
            DocumentRepository documentRepository,
            NotificationRepository notificationRepository,
            DocumentService documentService,
            AttendanceService attendanceService,
            EnrollmentService enrollmentService,
            PlacementService placementService,
            OjtEnrollmentRepository enrollmentRepository,
            PlacementRepository placementRepository,
            CompanySupervisorRepository supervisorRepository,
            AcademicTermRepository termRepository,
            AuditQueryService auditQueryService
    ) {
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.internshipRepository = internshipRepository;
        this.certificateRepository = certificateRepository;
        this.documentRepository = documentRepository;
        this.notificationRepository = notificationRepository;
        this.documentService = documentService;
        this.attendanceService = attendanceService;
        this.enrollmentService = enrollmentService;
        this.placementService = placementService;
        this.enrollmentRepository = enrollmentRepository;
        this.placementRepository = placementRepository;
        this.supervisorRepository = supervisorRepository;
        this.termRepository = termRepository;
        this.auditQueryService = auditQueryService;
    }

    @Transactional(readOnly = true)
    public StudentDashboardResponse student(Long userId) {
        StudentProfile student = studentProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> notFound("STUDENT_NOT_FOUND", "Student profile not found."));

        List<Application> applications = applicationRepository
                .findByStudent_IdOrderByAppliedAtDesc(student.getId());
        Map<ApplicationStatus, Integer> applicationCounts = counts(applications);
        List<DocumentView> documents = documentService
                .listForOwner(DocumentOwnerType.STUDENT, student.getId());
        StudentAttendanceSummary progress = attendanceService.progressForStudent(student.getId());
        EnrollmentResponse enrollment = enrollmentService.currentForStudent(student.getId());
        PlacementResponse placement = placementService.currentForStudent(student.getId());

        return new StudentDashboardResponse(
                fullName(student),
                student.getStudentNumber(),
                student.getProgram(),
                student.getYearLevel(),
                student.getVerificationStatus(),
                progress,
                enrollment,
                placement,
                applications.size(),
                applicationCounts.getOrDefault(ApplicationStatus.SUBMITTED, 0),
                applicationCounts.getOrDefault(ApplicationStatus.SHORTLISTED, 0),
                applicationCounts.getOrDefault(ApplicationStatus.ACCEPTED, 0),
                applicationCounts.getOrDefault(ApplicationStatus.REJECTED, 0),
                applicationCounts.getOrDefault(ApplicationStatus.WITHDRAWN, 0),
                documents.size(),
                (int) documents.stream().filter(DocumentView::uploaded).count(),
                (int) documents.stream().filter(doc -> doc.status().equals("VERIFIED")).count(),
                (int) documents.stream()
                        .filter(doc -> doc.uploaded() && doc.status().equals("PENDING"))
                        .count(),
                certificateRepository.findByApplication_Student_IdOrderByIssuedAtDesc(student.getId()).size(),
                notificationRepository.countByUserIdAndReadAtIsNull(userId),
                internshipRepository.countByStatus(InternshipStatus.OPEN)
        );
    }

    @Transactional(readOnly = true)
    public CompanyDashboardResponse company(Long userId) {
        CompanyProfile company = companyProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> notFound("COMPANY_NOT_FOUND", "Company profile not found."));

        List<Internship> postings = internshipRepository
                .findByCompany_IdOrderByCreatedAtDesc(company.getId());
        List<Application> applications = applicationRepository
                .findByInternship_Company_IdOrderByAppliedAtDesc(company.getId());
        Map<ApplicationStatus, Integer> applicationCounts = counts(applications);
        List<DocumentView> documents = documentService
                .listForOwner(DocumentOwnerType.COMPANY, company.getId());

        int totalSlots = postings.stream().mapToInt(Internship::getTotalSlots).sum();
        int acceptedSlots = postings.stream().mapToInt(Internship::getAcceptedCount).sum();
        long supervisors = supervisorRepository.countByCompany_Id(company.getId());
        long activePlacements = placementRepository
                .countByApplication_Internship_Company_IdAndStatus(company.getId(), PlacementStatus.ACTIVE);
        long completedPlacements = placementRepository
                .countByApplication_Internship_Company_IdAndStatus(company.getId(), PlacementStatus.COMPLETED);

        return new CompanyDashboardResponse(
                company.getCompanyName(),
                company.getVerificationStatus(),
                company.getMoaReference(),
                company.getMoaValidFrom(),
                company.getMoaValidUntil(),
                moaStatus(company),
                supervisors,
                activePlacements,
                completedPlacements,
                postings.size(),
                (int) postings.stream().filter(p -> p.getStatus() == InternshipStatus.OPEN).count(),
                (int) postings.stream().filter(p -> p.getStatus() == InternshipStatus.DRAFT).count(),
                (int) postings.stream().filter(p -> p.getStatus() == InternshipStatus.CLOSED).count(),
                totalSlots,
                acceptedSlots,
                applications.size(),
                applicationCounts.getOrDefault(ApplicationStatus.SUBMITTED, 0),
                applicationCounts.getOrDefault(ApplicationStatus.SHORTLISTED, 0),
                applicationCounts.getOrDefault(ApplicationStatus.ACCEPTED, 0),
                applicationCounts.getOrDefault(ApplicationStatus.REJECTED, 0),
                applicationCounts.getOrDefault(ApplicationStatus.WITHDRAWN, 0),
                documents.size(),
                (int) documents.stream().filter(DocumentView::uploaded).count(),
                (int) documents.stream().filter(doc -> doc.status().equals("VERIFIED")).count(),
                (int) documents.stream()
                        .filter(doc -> doc.uploaded() && doc.status().equals("PENDING"))
                        .count(),
                certificateRepository.findByIssuedBy_IdOrderByIssuedAtDesc(userId).size(),
                notificationRepository.countByUserIdAndReadAtIsNull(userId)
        );
    }

    @Transactional(readOnly = true)
    public CoordinatorDashboardResponse coordinator() {
        List<CoordinatorDashboardResponse.AtRiskStudent> atRisk = new ArrayList<>();
        for (Application application : applicationRepository
                .findByStatusOrderByDecidedAtDesc(ApplicationStatus.ACCEPTED)) {
            StudentAttendanceSummary progress = attendanceService
                    .progressForStudent(application.getStudent().getId());
            if (progress != null && progress.progressPercent() < 50) {
                atRisk.add(new CoordinatorDashboardResponse.AtRiskStudent(
                        application.getStudent().getId(),
                        application.getStudent().getUser().getId(),
                        fullName(application.getStudent()),
                        application.getStudent().getStudentNumber(),
                        application.getInternship().getCompany().getCompanyName(),
                        application.getInternship().getPositionTitle(),
                        progress.completedHours(),
                        progress.requiredHours(),
                        progress.progressPercent()
                ));
            }
        }
        atRisk.sort((left, right) -> Double.compare(left.progressPercent(), right.progressPercent()));

        return new CoordinatorDashboardResponse(
                userRepository.countByRole(Role.STUDENT),
                companyProfileRepository.count(),
                companyProfileRepository.countByVerificationStatus("PENDING"),
                documentRepository.countByStatus(DocumentStatus.PENDING),
                internshipRepository.countByStatus(InternshipStatus.OPEN),
                applicationRepository.countByStatus(ApplicationStatus.ACCEPTED),
                placementRepository.countByStatus(PlacementStatus.ACTIVE),
                enrollmentRepository.countByStatus(EnrollmentStatus.ACTIVE),
                supervisorRepository.count(),
                certificateRepository.count(),
                termRepository.findFirstByActiveTrue().map(AcademicTerm::getName).orElse(null),
                atRisk,
                auditQueryService.search(null, null, null, null, null, 0, 6).content()
        );
    }

    private String moaStatus(CompanyProfile company) {
        LocalDate today = LocalDate.now();
        if (company.getMoaValidUntil() == null) {
            return "NOT_SET";
        }
        if (company.getMoaValidUntil().isBefore(today)) {
            return "EXPIRED";
        }
        if (company.getMoaValidFrom() != null && company.getMoaValidFrom().isAfter(today)) {
            return "NOT_STARTED";
        }
        return "VALID";
    }

    private Map<ApplicationStatus, Integer> counts(List<Application> applications) {
        Map<ApplicationStatus, Integer> counts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            counts.put(status, 0);
        }
        for (Application application : applications) {
            counts.merge(application.getStatus(), 1, Integer::sum);
        }
        return counts;
    }

    private String fullName(StudentProfile student) {
        String name = ((student.getUser().getFirstName() == null ? "" : student.getUser().getFirstName())
                + " " + (student.getUser().getLastName() == null ? "" : student.getUser().getLastName())).trim();
        return name.isBlank() ? student.getStudentNumber() : name;
    }

    private ApiException notFound(String code, String message) {
        return new ApiException(HttpStatus.NOT_FOUND, code, message);
    }
}
