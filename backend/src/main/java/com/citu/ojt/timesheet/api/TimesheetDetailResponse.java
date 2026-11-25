package com.citu.ojt.timesheet.api;

import java.util.List;

public record TimesheetDetailResponse(
        TimesheetResponse timesheet,
        List<AttendanceSessionResponse> sessions
) {
}
