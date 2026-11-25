package com.citu.ojt.term.repository;

import com.citu.ojt.term.domain.TermHoliday;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TermHolidayRepository extends JpaRepository<TermHoliday, Long> {

    List<TermHoliday> findByTerm_IdOrderByHolidayDateAsc(Long termId);

    List<TermHoliday> findByTerm_IdAndHolidayDateBetween(Long termId, LocalDate from, LocalDate to);

    Optional<TermHoliday> findByIdAndTerm_Id(Long id, Long termId);

    boolean existsByTerm_IdAndHolidayDate(Long termId, LocalDate holidayDate);
}
