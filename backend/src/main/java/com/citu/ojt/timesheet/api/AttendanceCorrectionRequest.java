package com.citu.ojt.timesheet.api;

import com.citu.ojt.attendance.domain.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record AttendanceCorrectionRequest(
        LocalTime timeIn,
        LocalTime timeOut,
        @NotNull AttendanceStatus status,
        @Size(max = 500) String remarks
) {
}
