package com.citu.ojt.term.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.term.api.HolidayRequest;
import com.citu.ojt.term.api.HolidayResponse;
import com.citu.ojt.term.domain.AcademicTerm;
import com.citu.ojt.term.domain.TermHoliday;
import com.citu.ojt.term.repository.AcademicTermRepository;
import com.citu.ojt.term.repository.TermHolidayRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class TermHolidayService {

    private final TermHolidayRepository holidayRepository;
    private final AcademicTermRepository termRepository;
    private final AuditService auditService;

    public TermHolidayService(
            TermHolidayRepository holidayRepository,
            AcademicTermRepository termRepository,
            AuditService auditService
    ) {
        this.holidayRepository = holidayRepository;
        this.termRepository = termRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<HolidayResponse> list(Long termId) {
        requireTerm(termId);
        return holidayRepository.findByTerm_IdOrderByHolidayDateAsc(termId).stream()
                .map(HolidayResponse::from)
                .toList();
    }

    @Transactional
    public HolidayResponse create(Long termId, HolidayRequest request, Long actorId) {
        AcademicTerm term = requireTerm(termId);
        if (request.date().isBefore(term.getStartDate()) || request.date().isAfter(term.getEndDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "HOLIDAY_OUTSIDE_TERM",
                    "The holiday date must fall inside the academic term.");
        }
        if (holidayRepository.existsByTerm_IdAndHolidayDate(termId, request.date())) {
            throw new ApiException(HttpStatus.CONFLICT, "HOLIDAY_EXISTS",
                    "A holiday already exists for this date.");
        }

        TermHoliday holiday = new TermHoliday();
        holiday.setTerm(term);
        holiday.setHolidayDate(request.date());
        holiday.setName(request.name().trim());
        holiday = holidayRepository.save(holiday);

        auditService.record(actorId, "HOLIDAY_CREATE", "TERM_HOLIDAY", holiday.getId(), null,
                Map.of("date", holiday.getHolidayDate().toString(), "name", holiday.getName()));
        return HolidayResponse.from(holiday);
    }

    @Transactional
    public void delete(Long termId, Long holidayId, Long actorId) {
        requireTerm(termId);
        TermHoliday holiday = holidayRepository.findByIdAndTerm_Id(holidayId, termId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "HOLIDAY_NOT_FOUND", "Holiday was not found."));
        holidayRepository.delete(holiday);
        auditService.record(actorId, "HOLIDAY_DELETE", "TERM_HOLIDAY", holidayId,
                Map.of("date", holiday.getHolidayDate().toString(), "name", holiday.getName()), null);
    }

    private AcademicTerm requireTerm(Long termId) {
        return termRepository.findById(termId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "TERM_NOT_FOUND", "Academic term was not found."));
    }
}
