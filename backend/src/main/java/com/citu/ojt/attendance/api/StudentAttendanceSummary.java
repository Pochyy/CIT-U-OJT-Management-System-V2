package com.citu.ojt.attendance.api;

import java.time.LocalDate;

public record StudentAttendanceSummary(
        Long applicationId,
        String positionTitle,
        String companyName,
        LocalDate startDate,
        double requiredHours,
        double completedHours,
        int expectedDays,
        int presentDays,
        int lateDays,
        int absentDays,
        int leaveDays,
        double attendanceRate,
        double progressPercent,
        String todayStatus,
        String todayTimeIn,
        String todayTimeOut,
        boolean canTimeIn,
        boolean canTimeOut
) {
}
