package com.citu.ojt.term.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.term.api.AcademicTermRequest;
import com.citu.ojt.term.domain.AcademicTerm;
import com.citu.ojt.term.domain.TermSemester;
import com.citu.ojt.term.repository.AcademicTermRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AcademicTermServiceTest {

    @Mock
    private AcademicTermRepository termRepository;
    @Mock
    private AuditService auditService;

    private AcademicTermService service;

    @BeforeEach
    void setUp() {
        service = new AcademicTermService(termRepository, auditService);
        when(termRepository.save(any(AcademicTerm.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(termRepository.findFirstByActiveTrue()).thenReturn(Optional.empty());
        when(termRepository.findByActiveTrue()).thenReturn(List.of());
    }

    @Test
    void createsFirstTermAsActive() {
        var response = service.create(new AcademicTermRequest(
                "OJT 2026-2027",
                "2026-2027",
                TermSemester.FIRST,
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 12, 18),
                BigDecimal.valueOf(486),
                false
        ), 99L);

        assertThat(response.name()).isEqualTo("OJT 2026-2027");
        assertThat(response.active()).isTrue();
        verify(auditService).record(eq(99L), eq("TERM_CREATE"), eq("ACADEMIC_TERM"), any(), any(), any());
    }

    @Test
    void activatesTermAndDeactivatesOthers() {
        AcademicTerm old = term(1L, "Old", true);
        AcademicTerm next = term(2L, "Next", false);
        when(termRepository.findById(2L)).thenReturn(Optional.of(next));
        when(termRepository.findByActiveTrue()).thenReturn(List.of(old));

        var response = service.activate(2L, 99L);

        assertThat(response.active()).isTrue();
        assertThat(old.isActive()).isFalse();
        verify(termRepository).saveAll(List.of(old));
        verify(auditService).record(eq(99L), eq("TERM_ACTIVATE"), eq("ACADEMIC_TERM"), eq(2L), any(), any());
    }

    @Test
    void rejectsInvalidDates() {
        assertThatThrownBy(() -> service.create(new AcademicTermRequest(
                "Bad term",
                "2026-2027",
                TermSemester.FIRST,
                LocalDate.of(2026, 12, 18),
                LocalDate.of(2026, 6, 1),
                BigDecimal.valueOf(486),
                true
        ), 99L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("INVALID_TERM_DATES"));
    }

    private AcademicTerm term(Long id, String name, boolean active) {
        AcademicTerm term = new AcademicTerm();
        term.setId(id);
        term.setName(name);
        term.setSchoolYear("2026-2027");
        term.setSemester(TermSemester.FIRST);
        term.setStartDate(LocalDate.of(2026, 6, 1));
        term.setEndDate(LocalDate.of(2026, 12, 18));
        term.setRequiredHours(BigDecimal.valueOf(486));
        term.setActive(active);
        return term;
    }
}
