package com.citu.ojt.timesheet.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.attendance.domain.AttendanceSession;
import com.citu.ojt.attendance.repository.AttendanceRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.service.OjtAccessService;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.notification.service.NotificationService;
import com.citu.ojt.timesheet.api.AttendanceCorrectionRequest;
import com.citu.ojt.timesheet.api.AttendanceSessionResponse;
import com.citu.ojt.timesheet.api.TimesheetDetailResponse;
import com.citu.ojt.timesheet.api.TimesheetResponse;
import com.citu.ojt.timesheet.api.TimesheetReviewRequest;
import com.citu.ojt.timesheet.api.TimesheetSubmitRequest;
import com.citu.ojt.timesheet.domain.Timesheet;
import com.citu.ojt.timesheet.domain.TimesheetStatus;
import com.citu.ojt.timesheet.repository.TimesheetRepository;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TimesheetService {

    private final TimesheetRepository timesheetRepository;
    private final AttendanceRepository attendanceRepository;
    private final OjtAccessService accessService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    public TimesheetService(
            TimesheetRepository timesheetRepository,
            AttendanceRepository attendanceRepository,
            OjtAccessService accessService,
            NotificationService notificationService,
            UserRepository userRepository,
            AuditService auditService,
            Clock clock
    ) {
        this.timesheetRepository = timesheetRepository;
        this.attendanceRepository = attendanceRepository;
        this.accessService = accessService;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public TimesheetResponse submit(Long studentUserId, TimesheetSubmitRequest request) {
        Application application = accessService.requireAcceptedForStudent(studentUserId);
        LocalDate weekStart = mondayOf(request.weekStart());
        LocalDate weekEnd = weekStart.plusDays(6);
        LocalDate today = today();
        if (weekEnd.isAfter(today)) {
            throw new ApiException(HttpStatus.CONFLICT, "WEEK_NOT_FINISHED",
                    "You can submit a timesheet after the week has ended.");
        }

        Timesheet timesheet = timesheetRepository
                .findByApplication_IdAndWeekStart(application.getId(), weekStart)
                .orElseGet(Timesheet::new);
        if (timesheet.getId() != null && timesheet.getStatus() == TimesheetStatus.APPROVED) {
            throw new ApiException(HttpStatus.CONFLICT, "TIMESHEET_APPROVED",
                    "This week has already been approved and cannot be changed.");
        }

        List<AttendanceSession> sessions = attendanceRepository
                .findByApplication_IdAndWorkDateBetweenOrderByWorkDateAsc(
                        application.getId(), weekStart, weekEnd);
        int totalMinutes = sessions.stream()
                .map(AttendanceSession::getMinutesWorked)
                .filter(value -> value != null)
                .mapToInt(Integer::intValue)
                .sum();

        timesheet.setApplication(application);
        timesheet.setWeekStart(weekStart);
        timesheet.setWeekEnd(weekEnd);
        timesheet.setStatus(TimesheetStatus.SUBMITTED);
        timesheet.setSubmittedAt(LocalDateTime.now(clock));
        timesheet.setReviewedAt(null);
        timesheet.setReviewedBy(null);
        timesheet.setReviewNotes(null);
        timesheet.setTotalMinutes(totalMinutes);
        timesheet = timesheetRepository.save(timesheet);

        notificationService.create(
                application.getInternship().getCompany().getUser().getId(),
                "TIMESHEET_SUBMITTED",
                "Timesheet submitted",
                fullName(application) + " submitted a timesheet for " + weekStart + " to " + weekEnd + ".",
                "TIMESHEET",
                timesheet.getId()
        );
        auditService.record(studentUserId, "TIMESHEET_SUBMIT", "TIMESHEET", timesheet.getId(), null,
                Map.of("weekStart", weekStart.toString(), "totalMinutes", totalMinutes));
        return TimesheetResponse.from(timesheet);
    }

    @Transactional(readOnly = true)
    public List<TimesheetResponse> listForStudent(Long studentUserId) {
        Application application = accessService.requireAcceptedForStudent(studentUserId);
        return timesheetRepository.findByApplication_IdOrderByWeekStartDesc(application.getId())
                .stream()
                .map(TimesheetResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TimesheetResponse> listForCompany(Long companyUserId) {
        CompanyProfile company = accessService.requireCompany(companyUserId);
        return timesheetRepository
                .findByApplication_Internship_Company_IdOrderByWeekStartDesc(company.getId())
                .stream()
                .map(TimesheetResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TimesheetDetailResponse detailForCompany(Long companyUserId, Long timesheetId) {
        CompanyProfile company = accessService.requireCompany(companyUserId);
        Timesheet timesheet = requireTimesheet(timesheetId);
        accessService.assertCompanyOwns(timesheet.getApplication(), company);

        List<AttendanceSessionResponse> sessions = attendanceRepository
                .findByApplication_IdAndWorkDateBetweenOrderByWorkDateAsc(
                        timesheet.getApplication().getId(),
                        timesheet.getWeekStart(),
                        timesheet.getWeekEnd())
                .stream()
                .map(AttendanceSessionResponse::from)
                .toList();
        return new TimesheetDetailResponse(TimesheetResponse.from(timesheet), sessions);
    }

    @Transactional
    public TimesheetResponse review(Long companyUserId, Long timesheetId, TimesheetReviewRequest request) {
        CompanyProfile company = accessService.requireCompany(companyUserId);
        Timesheet timesheet = requireTimesheet(timesheetId);
        accessService.assertCompanyOwns(timesheet.getApplication(), company);

        if (request.status() != TimesheetStatus.APPROVED
                && request.status() != TimesheetStatus.REJECTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TIMESHEET_STATUS",
                    "Timesheet status must be APPROVED or REJECTED.");
        }
        if (timesheet.getStatus() == TimesheetStatus.APPROVED) {
            throw new ApiException(HttpStatus.CONFLICT, "TIMESHEET_APPROVED",
                    "This timesheet has already been approved.");
        }

        String before = timesheet.getStatus().name();
        timesheet.setStatus(request.status());
        timesheet.setReviewNotes(request.notes() == null || request.notes().isBlank()
                ? null
                : request.notes().trim());
        timesheet.setReviewedAt(LocalDateTime.now(clock));
        timesheet.setReviewedBy(userRepository.getReferenceById(companyUserId));
        timesheet = timesheetRepository.save(timesheet);

        Long studentUserId = timesheet.getApplication().getStudent().getUser().getId();
        notificationService.create(
                studentUserId,
                "TIMESHEET_STATUS",
                "Timesheet " + request.status().name().toLowerCase(),
                "Your timesheet for " + timesheet.getWeekStart() + " to " + timesheet.getWeekEnd()
                        + " was " + request.status().name().toLowerCase() + ".",
                "TIMESHEET",
                timesheet.getId()
        );
        auditService.record(companyUserId, "TIMESHEET_REVIEW", "TIMESHEET", timesheet.getId(),
                Map.of("status", before), Map.of("status", timesheet.getStatus().name()));
        return TimesheetResponse.from(timesheet);
    }

    @Transactional
    public AttendanceSessionResponse correctAttendance(
            Long companyUserId,
            Long sessionId,
            AttendanceCorrectionRequest request
    ) {
        CompanyProfile company = accessService.requireCompany(companyUserId);
        AttendanceSession session = attendanceRepository.findById(sessionId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ATTENDANCE_NOT_FOUND", "Attendance record was not found."));
        accessService.assertCompanyOwns(session.getApplication(), company);

        LocalDate weekStart = mondayOf(session.getWorkDate());
        timesheetRepository.findByApplication_IdAndWeekStart(session.getApplication().getId(), weekStart)
                .filter(timesheet -> timesheet.getStatus() == TimesheetStatus.APPROVED)
                .ifPresent(timesheet -> {
                    throw new ApiException(HttpStatus.CONFLICT, "TIMESHEET_APPROVED",
                            "This week has been approved and can no longer be corrected.");
                });

        if (request.timeIn() != null && request.timeOut() != null
                && request.timeOut().isBefore(request.timeIn())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ATTENDANCE_TIMES",
                    "Time out cannot be earlier than time in.");
        }

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("timeIn", session.getTimeIn() == null ? null : session.getTimeIn().toString());
        before.put("timeOut", session.getTimeOut() == null ? null : session.getTimeOut().toString());
        before.put("status", session.getStatus().name());
        before.values().removeIf(value -> value == null);

        session.setTimeIn(request.timeIn());
        session.setTimeOut(request.timeOut());
        session.setStatus(request.status());
        session.setRemarks(request.remarks() == null || request.remarks().isBlank()
                ? null
                : request.remarks().trim());
        session.setSource("COMPANY");
        if (request.timeIn() != null && request.timeOut() != null) {
            session.setMinutesWorked((int) Math.max(0,
                    Duration.between(request.timeIn(), request.timeOut()).toMinutes()));
        } else {
            session.setMinutesWorked(null);
        }
        session = attendanceRepository.save(session);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("timeIn", session.getTimeIn() == null ? null : session.getTimeIn().toString());
        after.put("timeOut", session.getTimeOut() == null ? null : session.getTimeOut().toString());
        after.put("status", session.getStatus().name());
        after.values().removeIf(value -> value == null);
        auditService.record(companyUserId, "ATTENDANCE_CORRECTION", "ATTENDANCE_SESSION", session.getId(),
                before, after);

        return AttendanceSessionResponse.from(session);
    }

    private Timesheet requireTimesheet(Long id) {
        return timesheetRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "TIMESHEET_NOT_FOUND", "Timesheet was not found."));
    }

    private LocalDate mondayOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(java.time.ZoneId.of("Asia/Manila")));
    }

    private String fullName(Application application) {
        String name = ((application.getStudent().getUser().getFirstName() == null
                ? "" : application.getStudent().getUser().getFirstName()) + " "
                + (application.getStudent().getUser().getLastName() == null
                ? "" : application.getStudent().getUser().getLastName())).trim();
        return name.isBlank() ? application.getStudent().getStudentNumber() : name;
    }
}
