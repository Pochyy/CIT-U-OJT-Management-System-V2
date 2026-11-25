package com.citu.ojt.term.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.term.api.AcademicTermRequest;
import com.citu.ojt.term.api.AcademicTermResponse;
import com.citu.ojt.term.domain.AcademicTerm;
import com.citu.ojt.term.repository.AcademicTermRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class AcademicTermService {

    private final AcademicTermRepository termRepository;
    private final AuditService auditService;

    public AcademicTermService(AcademicTermRepository termRepository, AuditService auditService) {
        this.termRepository = termRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<AcademicTermResponse> list() {
        return termRepository.findAllByOrderByStartDateDesc().stream()
                .map(AcademicTermResponse::from)
                .toList();
    }

    @Transactional
    public AcademicTermResponse create(AcademicTermRequest request, Long actorId) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TERM_DATES",
                    "The term end date must be on or after the start date.");
        }

        AcademicTerm term = new AcademicTerm();
        term.setName(request.name().trim());
        term.setSchoolYear(request.schoolYear().trim());
        term.setSemester(request.semester());
        term.setStartDate(request.startDate());
        term.setEndDate(request.endDate());
        term.setRequiredHours(request.requiredHours());

        boolean activate = request.active() || termRepository.findFirstByActiveTrue().isEmpty();
        if (activate) {
            deactivateAll();
        }
        term.setActive(activate);
        term = termRepository.save(term);

        auditService.record(actorId, "TERM_CREATE", "ACADEMIC_TERM", term.getId(), null,
                Map.of("name", term.getName(), "active", term.isActive()));
        return AcademicTermResponse.from(term);
    }

    @Transactional
    public AcademicTermResponse activate(Long termId, Long actorId) {
        AcademicTerm term = termRepository.findById(termId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "TERM_NOT_FOUND", "Academic term not found."));

        deactivateAll();
        term.setActive(true);
        term = termRepository.save(term);
        auditService.record(actorId, "TERM_ACTIVATE", "ACADEMIC_TERM", term.getId(), null,
                Map.of("name", term.getName()));
        return AcademicTermResponse.from(term);
    }

    private void deactivateAll() {
        List<AcademicTerm> active = termRepository.findByActiveTrue();
        for (AcademicTerm term : active) {
            term.setActive(false);
        }
        termRepository.saveAll(active);
    }
}
