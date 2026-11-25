package com.citu.ojt.attendance.api;

import com.citu.ojt.attendance.domain.AttendanceSession;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public record AttendanceDayView(
        LocalDate date,
        String timeIn,
        String timeOut,
        String status,
        Integer minutesWorked,
        String remarks
) {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    public static AttendanceDayView from(AttendanceSession session) {
        return new AttendanceDayView(
                session.getWorkDate(),
                session.getTimeIn() == null ? null : session.getTimeIn().format(TIME_FMT),
                session.getTimeOut() == null ? null : session.getTimeOut().format(TIME_FMT),
                session.getStatus().name(),
                session.getMinutesWorked(),
                session.getRemarks()
        );
    }
}
