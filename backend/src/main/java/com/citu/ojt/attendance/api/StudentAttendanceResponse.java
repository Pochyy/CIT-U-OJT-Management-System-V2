package com.citu.ojt.attendance.api;

import java.util.List;

public record StudentAttendanceResponse(
        StudentAttendanceSummary summary,
        List<AttendanceDayView> recent
) {
}
