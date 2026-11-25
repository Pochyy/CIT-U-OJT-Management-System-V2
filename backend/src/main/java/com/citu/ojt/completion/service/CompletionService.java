package com.citu.ojt.completion.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.domain.AttendanceSession;
import com.citu.ojt.attendance.repository.AttendanceRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.service.OjtAccessService;
import com.citu.ojt.completion.api.CompletionSignoffRequest;
import com.citu.ojt.completion.api.CompletionStatusResponse;
import com.citu.ojt.completion.domain.CompletionSignoff;
import com.citu.ojt.completion.repository.CompletionSignoffRepository;
import com.citu.ojt.document.api.DocumentView;
import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.service.DocumentService;
import com.citu.ojt.enrollment.domain.OjtEnrollment;
import com.citu.ojt.evaluation.domain.EvaluationRole;
import com.citu.ojt.evaluation.repository.EvaluationRepository;
import com.citu.ojt.placement.domain.Placement;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class CompletionService {

    private final ApplicationRepository applicationRepository;
    private final PlacementRepository placementRepository;
    private final AttendanceRepository attendanceRepository;
    private final DocumentService documentService;
    private final EvaluationRepository evaluationRepository;
    private final CompletionSignoffRepository signoffRepository;
    private final UserRepository userRepository;
    private final OjtAccessService accessService;
    private final AuditService auditService;
    private final Clock clock;

    public CompletionService(
            ApplicationRepository applicationRepository,
            PlacementRepository placementRepository,
            AttendanceRepository attendanceRepository,
            DocumentService documentService,
            EvaluationRepository evaluationRepository,
            CompletionSignoffRepository signoffRepository,
            UserRepository userRepository,
            OjtAccessService accessService,
            AuditService auditService,
            Clock clock
    ) {
        this.applicationRepository = applicationRepository;
        this.placementRepository = placementRepository;
        this.attendanceRepository = attendanceRepository;
        this.documentService = documentService;
        this.evaluationRepository = evaluationRepository;
        this.signoffRepository = signoffRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CompletionStatusResponse statusForStudent(Long studentProfileId) {
        Application application = applicationRepository
                .findFirstByStudent_IdAndStatusOrderByDecidedAtDesc(
                        studentProfileId, ApplicationStatus.ACCEPTED)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "NO_ACTIVE_INTERNSHIP",
                        "This student does not have an accepted placement."));
        return status(application);
    }

    @Transactional(readOnly = true)
    public CompletionStatusResponse statusForApplication(Long applicationId) {
        return status(requireApplication(applicationId));
    }

    @Transactional(readOnly = true)
    public boolean isSignedOff(Long applicationId) {
        return status(requireApplication(applicationId)).signedOff();
    }

    @Transactional
    public CompletionStatusResponse signoff(
            Long studentProfileId,
            CompletionSignoffRequest request,
            Long actorId
    ) {
        Application application = applicationRepository
                .findFirstByStudent_IdAndStatusOrderByDecidedAtDesc(
                        studentProfileId, ApplicationStatus.ACCEPTED)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "NO_ACTIVE_INTERNSHIP",
                        "This student does not have an accepted placement."));

        CompletionStatusResponse current = status(application);
        if (!current.documentsVerified() || !current.hoursComplete()
                || !current.evaluationsComplete()) {
            throw new ApiException(HttpStatus.CONFLICT, "COMPLETION_INCOMPLETE",
                    "Documents, hours, and all three evaluations must be complete before sign-off.");
        }

        CompletionSignoff signoff = signoffRepository.findByApplication_Id(application.getId())
                .orElseGet(CompletionSignoff::new);
        signoff.setApplication(application);
        signoff.setExitInterviewComplete(request.exitInterviewComplete());
        signoff.setClearanceComplete(request.clearanceComplete());
        signoff.setNotes(request.notes() == null || request.notes().isBlank()
                ? null
                : request.notes().trim());
        LocalDateTime now = LocalDateTime.now(clock);
        if (request.exitInterviewComplete() && request.clearanceComplete()) {
            signoff.setSignedOffBy(userRepository.getReferenceById(actorId));
            signoff.setSignedOffAt(now);
        } else {
            signoff.setSignedOffBy(null);
            signoff.setSignedOffAt(null);
        }
        signoff = signoffRepository.save(signoff);

        auditService.record(actorId, "COMPLETION_SIGNOFF", "APPLICATION", application.getId(), null,
                Map.of("signedOff", signoff.getSignedOffAt() != null,
                        "exitInterview", signoff.isExitInterviewComplete(),
                        "clearance", signoff.isClearanceComplete()));
        return status(application);
    }

    private CompletionStatusResponse status(Application application) {
        List<DocumentView> documents = documentService
                .listForOwner(DocumentOwnerType.STUDENT, application.getStudent().getId());
        boolean documentsVerified = documents.stream()
                .filter(DocumentView::required)
                .allMatch(document -> document.uploaded()
                        && "VERIFIED".equals(document.status()));

        Placement placement = placementRepository.findByApplication_Id(application.getId()).orElse(null);
        OjtEnrollment enrollment = placement == null ? null : placement.getEnrollment();
        double requiredHours = enrollment != null
                ? enrollment.getRequiredHours().doubleValue()
                : application.getInternship().getRequiredHours() == null
                        ? 486.0
                        : application.getInternship().getRequiredHours().doubleValue();
        double completedHours = round1(attendanceRepository
                .findByApplication_IdOrderByWorkDateAsc(application.getId())
                .stream()
                .map(AttendanceSession::getMinutesWorked)
                .filter(value -> value != null)
                .mapToInt(Integer::intValue)
                .sum() / 60.0);
        boolean hoursComplete = completedHours >= requiredHours;

        boolean studentEvaluation = evaluationRepository
                .existsByApplication_IdAndEvaluatorRole(application.getId(), EvaluationRole.STUDENT);
        boolean supervisorEvaluation = evaluationRepository
                .existsByApplication_IdAndEvaluatorRole(application.getId(), EvaluationRole.SUPERVISOR);
        boolean coordinatorEvaluation = evaluationRepository
                .existsByApplication_IdAndEvaluatorRole(application.getId(), EvaluationRole.COORDINATOR);
        boolean evaluationsComplete = studentEvaluation && supervisorEvaluation && coordinatorEvaluation;

        CompletionSignoff signoff = signoffRepository.findByApplication_Id(application.getId())
                .orElse(null);
        boolean exit = signoff != null && signoff.isExitInterviewComplete();
        boolean clearance = signoff != null && signoff.isClearanceComplete();
        boolean signedOff = signoff != null
                && signoff.getSignedOffAt() != null
                && documentsVerified
                && hoursComplete
                && evaluationsComplete;

        String name = ((application.getStudent().getUser().getFirstName() == null
                ? "" : application.getStudent().getUser().getFirstName()) + " "
                + (application.getStudent().getUser().getLastName() == null
                ? "" : application.getStudent().getUser().getLastName())).trim();

        return new CompletionStatusResponse(
                application.getId(),
                application.getStudent().getId(),
                name.isBlank() ? application.getStudent().getStudentNumber() : name,
                application.getStudent().getStudentNumber(),
                application.getInternship().getPositionTitle(),
                application.getInternship().getCompany().getCompanyName(),
                documentsVerified,
                hoursComplete,
                evaluationsComplete,
                studentEvaluation,
                supervisorEvaluation,
                coordinatorEvaluation,
                exit,
                clearance,
                signedOff,
                completedHours,
                requiredHours,
                signoff == null ? null : signoff.getSignedOffAt(),
                signoff == null || signoff.getSignedOffBy() == null
                        ? null
                        : displayName(signoff.getSignedOffBy().getFirstName(), signoff.getSignedOffBy().getLastName()),
                signoff == null ? null : signoff.getNotes()
        );
    }

    private Application requireApplication(Long applicationId) {
        return applicationRepository.findWithDetailsById(applicationId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found."));
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private String displayName(String firstName, String lastName) {
        String name = ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
        return name.isBlank() ? "Coordinator" : name;
    }
}
