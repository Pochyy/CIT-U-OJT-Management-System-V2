package com.citu.ojt.attendance.api;

import java.time.LocalDate;
import java.util.List;

public record CoordinatorAttendanceResponse(
        LocalDate from,
        LocalDate to,
        List<CoordinatorAttendanceRow> rows
) {
}
