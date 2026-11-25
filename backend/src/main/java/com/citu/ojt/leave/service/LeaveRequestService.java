package com.citu.ojt.leave.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.service.OjtAccessService;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.leave.api.LeaveCreateRequest;
import com.citu.ojt.leave.api.LeaveResponse;
import com.citu.ojt.leave.api.LeaveReviewRequest;
import com.citu.ojt.leave.domain.LeaveRequest;
import com.citu.ojt.leave.domain.LeaveStatus;
import com.citu.ojt.leave.repository.LeaveRequestRepository;
import com.citu.ojt.notification.service.NotificationService;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LeaveRequestService {

    private final LeaveRequestRepository leaveRepository;
    private final OjtAccessService accessService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    public LeaveRequestService(
            LeaveRequestRepository leaveRepository,
            OjtAccessService accessService,
            NotificationService notificationService,
            UserRepository userRepository,
            AuditService auditService,
            Clock clock
    ) {
        this.leaveRepository = leaveRepository;
        this.accessService = accessService;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public LeaveResponse create(Long studentUserId, LeaveCreateRequest request) {
        Application application = accessService.requireAcceptedForStudent(studentUserId);
        if (request.endDate().isBefore(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_LEAVE_DATES",
                    "The leave end date must be on or after the start date.");
        }
        if (request.startDate().isBefore(application.getInternship().getStartDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "LEAVE_BEFORE_PLACEMENT",
                    "Leave cannot start before your placement start date.");
        }
        if (leaveRepository.existsByApplication_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                application.getId(),
                List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                request.endDate(),
                request.startDate())) {
            throw new ApiException(HttpStatus.CONFLICT, "LEAVE_OVERLAP",
                    "You already have a pending or approved leave request for these dates.");
        }

        LeaveRequest leave = new LeaveRequest();
        leave.setApplication(application);
        leave.setStartDate(request.startDate());
        leave.setEndDate(request.endDate());
        leave.setLeaveType(request.leaveType());
        leave.setReason(request.reason().trim());
        leave.setStatus(LeaveStatus.PENDING);
        leave = leaveRepository.save(leave);

        notificationService.create(
                application.getInternship().getCompany().getUser().getId(),
                "LEAVE_REQUEST",
                "New leave request",
                fullName(application) + " requested " + request.leaveType().name().toLowerCase()
                        + " leave from " + request.startDate() + " to " + request.endDate() + ".",
                "LEAVE_REQUEST",
                leave.getId()
        );
        auditService.record(studentUserId, "LEAVE_CREATE", "LEAVE_REQUEST", leave.getId(), null,
                Map.of("startDate", request.startDate().toString(),
                        "endDate", request.endDate().toString(),
                        "type", request.leaveType().name()));

        return LeaveResponse.from(leave);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> listForStudent(Long studentUserId) {
        Application application = accessService.requireAcceptedForStudent(studentUserId);
        return leaveRepository.findByApplication_IdOrderByStartDateDesc(application.getId())
                .stream()
                .map(LeaveResponse::from)
                .toList();
    }

    @Transactional
    public LeaveResponse cancel(Long studentUserId, Long leaveId) {
        Application application = accessService.requireAcceptedForStudent(studentUserId);
        LeaveRequest leave = requireLeave(leaveId);
        if (!leave.getApplication().getId().equals(application.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "LEAVE_FORBIDDEN",
                    "This leave request does not belong to your placement.");
        }
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "LEAVE_NOT_PENDING",
                    "Only pending leave requests can be cancelled.");
        }
        leave.setStatus(LeaveStatus.CANCELLED);
        leave = leaveRepository.save(leave);
        auditService.record(studentUserId, "LEAVE_CANCEL", "LEAVE_REQUEST", leave.getId(),
                Map.of("status", "PENDING"), Map.of("status", "CANCELLED"));
        return LeaveResponse.from(leave);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> listForCompany(Long companyUserId) {
        CompanyProfile company = accessService.requireCompany(companyUserId);
        return leaveRepository.findByApplication_Internship_Company_IdOrderByCreatedAtDesc(company.getId())
                .stream()
                .map(LeaveResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> listForCoordinator() {
        return leaveRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(LeaveResponse::from)
                .toList();
    }

    @Transactional
    public LeaveResponse reviewForCompany(Long companyUserId, Long leaveId, LeaveReviewRequest request) {
        CompanyProfile company = accessService.requireCompany(companyUserId);
        LeaveRequest leave = requireLeave(leaveId);
        accessService.assertCompanyOwns(leave.getApplication(), company);
        return review(leave, request, companyUserId);
    }

    @Transactional
    public LeaveResponse reviewForCoordinator(Long coordinatorUserId, Long leaveId, LeaveReviewRequest request) {
        return review(requireLeave(leaveId), request, coordinatorUserId);
    }

    private LeaveResponse review(LeaveRequest leave, LeaveReviewRequest request, Long actorId) {
        if (request.status() != LeaveStatus.APPROVED && request.status() != LeaveStatus.REJECTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_LEAVE_STATUS",
                    "Leave can only be approved or rejected.");
        }
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "LEAVE_ALREADY_REVIEWED",
                    "This leave request has already been reviewed.");
        }

        String before = leave.getStatus().name();
        leave.setStatus(request.status());
        leave.setReviewNotes(request.notes() == null || request.notes().isBlank()
                ? null
                : request.notes().trim());
        leave.setReviewedAt(LocalDateTime.now(clock));
        leave.setReviewedBy(userRepository.getReferenceById(actorId));
        leave = leaveRepository.save(leave);

        notificationService.create(
                leave.getApplication().getStudent().getUser().getId(),
                "LEAVE_STATUS",
                "Leave request " + request.status().name().toLowerCase(),
                "Your leave request from " + leave.getStartDate() + " to " + leave.getEndDate()
                        + " was " + request.status().name().toLowerCase() + ".",
                "LEAVE_REQUEST",
                leave.getId()
        );
        auditService.record(actorId, "LEAVE_REVIEW", "LEAVE_REQUEST", leave.getId(),
                Map.of("status", before), Map.of("status", leave.getStatus().name()));
        return LeaveResponse.from(leave);
    }

    private LeaveRequest requireLeave(Long leaveId) {
        return leaveRepository.findWithDetailsById(leaveId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "LEAVE_NOT_FOUND", "Leave request was not found."));
    }

    private String fullName(Application application) {
        String name = ((application.getStudent().getUser().getFirstName() == null
                ? "" : application.getStudent().getUser().getFirstName()) + " "
                + (application.getStudent().getUser().getLastName() == null
                ? "" : application.getStudent().getUser().getLastName())).trim();
        return name.isBlank() ? application.getStudent().getStudentNumber() : name;
    }
}
