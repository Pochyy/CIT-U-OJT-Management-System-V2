package com.citu.ojt.attendance.api;

import java.util.Map;

public record CoordinatorAttendanceRow(
        Long applicationId,
        String studentName,
        String studentNumber,
        String companyName,
        String positionTitle,
        double requiredHours,
        double completedHours,
        double progressPercent,
        int presentDays,
        int lateDays,
        int absentDays,
        Map<String, AttendanceDayView> days
) {
}
