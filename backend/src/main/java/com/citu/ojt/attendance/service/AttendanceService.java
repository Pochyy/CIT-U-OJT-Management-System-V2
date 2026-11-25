package com.citu.ojt.attendance.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.api.AttendanceDayView;
import com.citu.ojt.attendance.api.CoordinatorAttendanceResponse;
import com.citu.ojt.attendance.api.CoordinatorAttendanceRow;
import com.citu.ojt.attendance.api.StudentAttendanceResponse;
import com.citu.ojt.attendance.api.StudentAttendanceSummary;
import com.citu.ojt.attendance.domain.AttendanceSession;
import com.citu.ojt.attendance.domain.AttendanceStatus;
import com.citu.ojt.attendance.repository.AttendanceRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.config.AttendanceProperties;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.leave.domain.LeaveRequest;
import com.citu.ojt.leave.domain.LeaveStatus;
import com.citu.ojt.leave.repository.LeaveRequestRepository;
import com.citu.ojt.placement.domain.Placement;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.term.domain.TermHoliday;
import com.citu.ojt.term.repository.TermHolidayRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AttendanceService {

    private static final double DEFAULT_REQUIRED_HOURS = 486.0;
    private static final DateTimeFormatter CSV_DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    private final ApplicationRepository applicationRepository;
    private final AttendanceRepository attendanceRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final PlacementRepository placementRepository;
    private final TermHolidayRepository holidayRepository;
    private final LeaveRequestRepository leaveRepository;
    private final AttendanceProperties properties;
    private final AuditService auditService;
    private final Clock clock;

    public AttendanceService(
            ApplicationRepository applicationRepository,
            AttendanceRepository attendanceRepository,
            StudentProfileRepository studentProfileRepository,
            PlacementRepository placementRepository,
            TermHolidayRepository holidayRepository,
            LeaveRequestRepository leaveRepository,
            AttendanceProperties properties,
            AuditService auditService,
            Clock clock
    ) {
        this.applicationRepository = applicationRepository;
        this.attendanceRepository = attendanceRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.placementRepository = placementRepository;
        this.holidayRepository = holidayRepository;
        this.leaveRepository = leaveRepository;
        this.properties = properties;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public StudentAttendanceResponse studentAttendance(Long studentUserId) {
        Application application = findAcceptedApplication(studentUserId);
        return new StudentAttendanceResponse(summary(application), recent(application.getId()));
    }

    @Transactional(readOnly = true)
    public StudentAttendanceSummary progressForStudent(Long studentProfileId) {
        return applicationRepository
                .findFirstByStudent_IdAndStatusOrderByDecidedAtDesc(
                        studentProfileId, ApplicationStatus.ACCEPTED)
                .map(this::summary)
                .orElse(null);
    }

    @Transactional
    public AttendanceDayView clockIn(Long studentUserId) {
        Application application = lockAcceptedApplication(studentUserId);
        LocalDate today = today();

        if (today.isBefore(application.getInternship().getStartDate())) {
            throw new ApiException(HttpStatus.CONFLICT, "INTERNSHIP_NOT_STARTED",
                    "Your OJT placement has not started yet.");
        }

        AttendanceSession session = attendanceRepository
                .findByApplication_IdAndWorkDate(application.getId(), today)
                .orElseGet(() -> newSession(application, today));

        if (session.getTimeIn() != null) {
            return AttendanceDayView.from(session);
        }

        LocalTime now = now();
        session.setTimeIn(now);
        session.setStatus(now.isAfter(properties.lateCutoff())
                ? AttendanceStatus.LATE
                : AttendanceStatus.PRESENT);
        session.setSource("STUDENT");
        session = attendanceRepository.save(session);

        auditService.record(studentUserId, "ATTENDANCE_TIME_IN", "ATTENDANCE_SESSION", session.getId(),
                null, Map.of("date", today.toString(), "timeIn", now.toString()));

        return AttendanceDayView.from(session);
    }

    @Transactional
    public AttendanceDayView clockOut(Long studentUserId) {
        Application application = lockAcceptedApplication(studentUserId);
        LocalDate today = today();

        AttendanceSession session = attendanceRepository
                .findByApplication_IdAndWorkDate(application.getId(), today)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "TIME_IN_REQUIRED",
                        "Record Time In before Time Out."));

        if (session.getTimeIn() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "TIME_IN_REQUIRED",
                    "Record Time In before Time Out.");
        }
        if (session.getTimeOut() != null) {
            return AttendanceDayView.from(session);
        }

        LocalTime now = now();
        if (now.isBefore(session.getTimeIn())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TIME_OUT",
                    "Time Out cannot be earlier than Time In.");
        }

        int minutes = (int) Math.max(0, Duration.between(session.getTimeIn(), now).toMinutes());
        session.setTimeOut(now);
        session.setMinutesWorked(minutes);
        session = attendanceRepository.save(session);

        auditService.record(studentUserId, "ATTENDANCE_TIME_OUT", "ATTENDANCE_SESSION", session.getId(),
                null, Map.of("date", today.toString(), "timeOut", now.toString(), "minutes", minutes));

        return AttendanceDayView.from(session);
    }

    @Transactional(readOnly = true)
    public CoordinatorAttendanceResponse coordinatorAttendance(LocalDate from, LocalDate to) {
        LocalDate[] range = resolveRange(from, to);
        LocalDate start = range[0];
        LocalDate end = range[1];

        List<Application> applications = applicationRepository
                .findByStatusOrderByDecidedAtDesc(ApplicationStatus.ACCEPTED);

        Map<Long, Map<LocalDate, AttendanceSession>> sessionsByApplication = attendanceRepository
                .findByWorkDateBetweenOrderByWorkDateAsc(start, end)
                .stream()
                .collect(Collectors.groupingBy(
                        session -> session.getApplication().getId(),
                        Collectors.toMap(AttendanceSession::getWorkDate, session -> session, (left, right) -> right)
                ));

        List<CoordinatorAttendanceRow> rows = new ArrayList<>();
        for (Application application : applications) {
            rows.add(buildCoordinatorRow(application, start, end,
                    sessionsByApplication.getOrDefault(application.getId(), Map.of())));
        }

        rows.sort(Comparator.comparing(CoordinatorAttendanceRow::studentName, String.CASE_INSENSITIVE_ORDER));
        return new CoordinatorAttendanceResponse(start, end, rows);
    }

    @Transactional(readOnly = true)
    public String exportCsv(LocalDate from, LocalDate to) {
        CoordinatorAttendanceResponse response = coordinatorAttendance(from, to);
        StringBuilder csv = new StringBuilder();
        csv.append("Student Number,Student Name,Company,Position,Present,Late,Absent,Hours Completed,Required Hours,Progress %\n");

        for (CoordinatorAttendanceRow row : response.rows()) {
            csv.append(csvValue(row.studentNumber())).append(',')
                    .append(csvValue(row.studentName())).append(',')
                    .append(csvValue(row.companyName())).append(',')
                    .append(csvValue(row.positionTitle())).append(',')
                    .append(row.presentDays()).append(',')
                    .append(row.lateDays()).append(',')
                    .append(row.absentDays()).append(',')
                    .append(String.format(java.util.Locale.ENGLISH, "%.1f", row.completedHours())).append(',')
                    .append(String.format(java.util.Locale.ENGLISH, "%.1f", row.requiredHours())).append(',')
                    .append(String.format(java.util.Locale.ENGLISH, "%.1f", row.progressPercent()))
                    .append('\n');
        }

        return csv.toString();
    }

    private CoordinatorAttendanceRow buildCoordinatorRow(
            Application application,
            LocalDate from,
            LocalDate to,
            Map<LocalDate, AttendanceSession> sessions
    ) {
        Internship internship = application.getInternship();
        StudentProfile student = application.getStudent();
        LocalDate today = today();
        Map<LocalDate, String> holidays = holidayDates(application, from, to);
        Map<LocalDate, String> leaves = leaveDates(application, from, to);

        Map<String, AttendanceDayView> days = new java.util.LinkedHashMap<>();
        int present = 0;
        int late = 0;
        int absent = 0;

        LocalDate cursor = from;
        while (!cursor.isAfter(to)) {
            if (isWeekday(cursor)) {
                AttendanceSession session = sessions.get(cursor);
                AttendanceDayView view;
                if (holidays.containsKey(cursor)) {
                    view = new AttendanceDayView(cursor, null, null, "HOLIDAY",
                            null, holidays.get(cursor));
                } else if (leaves.containsKey(cursor)) {
                    view = new AttendanceDayView(cursor, null, null, "LEAVE",
                            null, leaves.get(cursor));
                } else if (session != null) {
                    view = AttendanceDayView.from(session);
                    if (session.getStatus() == AttendanceStatus.PRESENT) {
                        present++;
                    } else if (session.getStatus() == AttendanceStatus.LATE) {
                        late++;
                    }
                } else if (cursor.isBefore(internship.getStartDate())
                        || !cursor.isBefore(today)) {
                    view = new AttendanceDayView(cursor, null, null, "NOT_STARTED", null, null);
                } else {
                    view = new AttendanceDayView(cursor, null, null, "ABSENT", null, null);
                    absent++;
                }
                days.put(cursor.format(CSV_DATE), view);
            }
            cursor = cursor.plusDays(1);
        }

        List<AttendanceSession> allSessions = attendanceRepository
                .findByApplication_IdOrderByWorkDateAsc(application.getId());
        double completedHours = hours(allSessions);
        double requiredHours = requiredHours(internship);
        double progress = requiredHours <= 0 ? 0 : Math.min(100, round1(completedHours / requiredHours * 100));

        return new CoordinatorAttendanceRow(
                application.getId(),
                fullName(student),
                student.getStudentNumber(),
                internship.getCompany().getCompanyName(),
                internship.getPositionTitle(),
                requiredHours,
                completedHours,
                progress,
                present,
                late,
                absent,
                days
        );
    }

    private StudentAttendanceSummary summary(Application application) {
        Internship internship = application.getInternship();
        List<AttendanceSession> sessions = attendanceRepository
                .findByApplication_IdOrderByWorkDateAsc(application.getId());

        LocalDate today = today();
        Map<LocalDate, String> holidays = holidayDates(application, internship.getStartDate(), today);
        Map<LocalDate, String> leaves = leaveDates(application, internship.getStartDate(), today);
        Map<LocalDate, AttendanceSession> sessionsByDate = sessions.stream()
                .collect(Collectors.toMap(AttendanceSession::getWorkDate, session -> session,
                        (left, right) -> right));

        int expectedDays = 0;
        int presentDays = 0;
        int lateDays = 0;
        int absentDays = 0;
        int leaveDays = 0;

        LocalDate cursor = internship.getStartDate();
        while (!cursor.isAfter(today)) {
            if (isWeekday(cursor) && !holidays.containsKey(cursor)) {
                expectedDays++;
                AttendanceSession session = sessionsByDate.get(cursor);
                if (leaves.containsKey(cursor)) {
                    leaveDays++;
                } else if (session != null && session.getStatus() == AttendanceStatus.PRESENT) {
                    presentDays++;
                } else if (session != null && session.getStatus() == AttendanceStatus.LATE) {
                    lateDays++;
                } else if (cursor.isBefore(today)) {
                    absentDays++;
                }
            }
            cursor = cursor.plusDays(1);
        }

        int countedDays = Math.max(0, expectedDays - leaveDays);
        double completedHours = hours(sessions);
        double requiredHours = requiredHours(internship);
        double attendanceRate = countedDays == 0
                ? 0
                : round1((presentDays + lateDays) * 100.0 / countedDays);
        double progress = requiredHours <= 0 ? 0 : Math.min(100, round1(completedHours / requiredHours * 100));

        AttendanceSession todaySession = sessionsByDate.get(today);
        boolean todayHoliday = holidays.containsKey(today);
        boolean todayLeave = leaves.containsKey(today);
        boolean canTimeIn = !today.isBefore(internship.getStartDate())
                && !todayHoliday
                && !todayLeave
                && (todaySession == null || todaySession.getTimeIn() == null);
        boolean canTimeOut = todaySession != null
                && todaySession.getTimeIn() != null
                && todaySession.getTimeOut() == null;

        AttendanceDayView todayView;
        if (todayHoliday) {
            todayView = new AttendanceDayView(today, null, null, "HOLIDAY", null, holidays.get(today));
        } else if (todayLeave) {
            todayView = new AttendanceDayView(today, null, null, "LEAVE", null, leaves.get(today));
        } else if (todaySession == null) {
            todayView = new AttendanceDayView(today, null, null, "NOT_STARTED", null, null);
        } else {
            todayView = AttendanceDayView.from(todaySession);
        }

        return new StudentAttendanceSummary(
                application.getId(),
                internship.getPositionTitle(),
                internship.getCompany().getCompanyName(),
                internship.getStartDate(),
                requiredHours,
                completedHours,
                expectedDays,
                presentDays,
                lateDays,
                absentDays,
                leaveDays,
                attendanceRate,
                progress,
                todayView.status(),
                todayView.timeIn(),
                todayView.timeOut(),
                canTimeIn,
                canTimeOut
        );
    }

    private Map<LocalDate, String> holidayDates(Application application, LocalDate from, LocalDate to) {
        Long termId = termIdFor(application);
        Map<LocalDate, String> holidays = new HashMap<>();
        if (termId == null) {
            return holidays;
        }
        for (TermHoliday holiday : holidayRepository
                .findByTerm_IdAndHolidayDateBetween(termId, from, to)) {
            holidays.put(holiday.getHolidayDate(), holiday.getName());
        }
        return holidays;
    }

    private Map<LocalDate, String> leaveDates(Application application, LocalDate from, LocalDate to) {
        Map<LocalDate, String> leaves = new HashMap<>();
        for (LeaveRequest leave : leaveRepository
                .findByApplication_IdAndStatus(application.getId(), LeaveStatus.APPROVED)) {
            LocalDate cursor = leave.getStartDate().isBefore(from) ? from : leave.getStartDate();
            LocalDate last = leave.getEndDate().isAfter(to) ? to : leave.getEndDate();
            while (!cursor.isAfter(last)) {
                leaves.put(cursor, leave.getLeaveType().name());
                cursor = cursor.plusDays(1);
            }
        }
        return leaves;
    }

    private Long termIdFor(Application application) {
        Placement placement = placementRepository.findByApplication_Id(application.getId()).orElse(null);
        if (placement == null || placement.getEnrollment() == null) {
            return null;
        }
        return placement.getEnrollment().getTerm().getId();
    }

    private List<AttendanceDayView> recent(Long applicationId) {
        List<AttendanceSession> sessions = attendanceRepository
                .findByApplication_IdOrderByWorkDateAsc(applicationId);
        int from = Math.max(0, sessions.size() - 14);
        List<AttendanceDayView> result = new ArrayList<>();
        for (int index = sessions.size() - 1; index >= from; index--) {
            result.add(AttendanceDayView.from(sessions.get(index)));
        }
        return result;
    }

    private Application findAcceptedApplication(Long studentUserId) {
        StudentProfile student = studentProfileRepository.findByUser_Id(studentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND",
                        "Student profile was not found."));
        return applicationRepository
                .findFirstByStudent_IdAndStatusOrderByDecidedAtDesc(student.getId(), ApplicationStatus.ACCEPTED)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NO_ACTIVE_INTERNSHIP",
                        "You do not have an accepted internship placement yet."));
    }

    private Application lockAcceptedApplication(Long studentUserId) {
        Application found = findAcceptedApplication(studentUserId);
        return applicationRepository.findByIdForUpdate(found.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND",
                        "Internship application was not found."));
    }

    private AttendanceSession newSession(Application application, LocalDate date) {
        AttendanceSession session = new AttendanceSession();
        session.setApplication(application);
        session.setWorkDate(date);
        session.setSource("STUDENT");
        return session;
    }

    private LocalDate[] resolveRange(LocalDate from, LocalDate to) {
        LocalDate today = today();
        LocalDate start = from == null
                ? today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
                : from;
        LocalDate end = to == null ? start.plusDays(4) : to;

        if (end.isBefore(start)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE",
                    "The end date must be on or after the start date.");
        }
        if (start.plusDays(31).isBefore(end)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DATE_RANGE_TOO_LARGE",
                    "Attendance ranges are limited to 31 days.");
        }
        return new LocalDate[]{start, end};
    }

    private boolean isWeekday(LocalDate date) {
        return switch (date.getDayOfWeek()) {
            case MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY -> true;
            default -> false;
        };
    }

    private double hours(List<AttendanceSession> sessions) {
        int minutes = sessions.stream()
                .map(AttendanceSession::getMinutesWorked)
                .filter(value -> value != null)
                .mapToInt(Integer::intValue)
                .sum();
        return round1(minutes / 60.0);
    }

    private double requiredHours(Internship internship) {
        return internship.getRequiredHours() == null
                ? DEFAULT_REQUIRED_HOURS
                : internship.getRequiredHours().doubleValue();
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private String fullName(StudentProfile student) {
        String name = ((student.getUser().getFirstName() == null ? "" : student.getUser().getFirstName()) + " "
                + (student.getUser().getLastName() == null ? "" : student.getUser().getLastName())).trim();
        return name.isBlank() ? student.getStudentNumber() : name;
    }

    private String csvValue(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(ZoneId.of(properties.zone())));
    }

    private LocalTime now() {
        return LocalTime.now(clock.withZone(ZoneId.of(properties.zone()))).withNano(0);
    }
}
