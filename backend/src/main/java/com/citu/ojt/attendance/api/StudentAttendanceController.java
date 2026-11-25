package com.citu.ojt.attendance.api;

import com.citu.ojt.attendance.service.AttendanceService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/student/attendance")
@PreAuthorize("hasRole('STUDENT')")
public class StudentAttendanceController {

    private final AttendanceService attendanceService;

    public StudentAttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping
    public ResponseEntity<StudentAttendanceResponse> get(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(attendanceService.studentAttendance(principal.userId()));
    }

    @PostMapping("/time-in")
    public ResponseEntity<AttendanceDayView> timeIn(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(attendanceService.clockIn(principal.userId()));
    }

    @PostMapping("/time-out")
    public ResponseEntity<AttendanceDayView> timeOut(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(attendanceService.clockOut(principal.userId()));
    }
}
