package com.citu.ojt.timesheet.api;

import com.citu.ojt.attendance.domain.AttendanceSession;

import java.time.LocalDate;
import java.time.LocalTime;

public record AttendanceSessionResponse(
        Long id,
        Long applicationId,
        LocalDate workDate,
        LocalTime timeIn,
        LocalTime timeOut,
        String status,
        Integer minutesWorked,
        String source,
        String remarks
) {

    public static AttendanceSessionResponse from(AttendanceSession session) {
        return new AttendanceSessionResponse(
                session.getId(),
                session.getApplication().getId(),
                session.getWorkDate(),
                session.getTimeIn(),
                session.getTimeOut(),
                session.getStatus().name(),
                session.getMinutesWorked(),
                session.getSource(),
                session.getRemarks()
        );
    }
}
