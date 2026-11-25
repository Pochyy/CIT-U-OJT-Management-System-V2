package com.citu.ojt.term.api;

import com.citu.ojt.term.domain.TermHoliday;

import java.time.LocalDate;

public record HolidayResponse(Long id, LocalDate date, String name) {

    public static HolidayResponse from(TermHoliday holiday) {
        return new HolidayResponse(holiday.getId(), holiday.getHolidayDate(), holiday.getName());
    }
}
