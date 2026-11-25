package com.citu.ojt.timesheet.repository;

import com.citu.ojt.timesheet.domain.Timesheet;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TimesheetRepository extends JpaRepository<Timesheet, Long> {

    Optional<Timesheet> findByApplication_IdAndWeekStart(Long applicationId, LocalDate weekStart);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "reviewedBy"
    })
    List<Timesheet> findByApplication_IdOrderByWeekStartDesc(Long applicationId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "reviewedBy"
    })
    List<Timesheet> findByApplication_Internship_Company_IdOrderByWeekStartDesc(Long companyId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "reviewedBy"
    })
    Optional<Timesheet> findWithDetailsById(Long id);

    boolean existsByApplication_IdAndWeekStartAndStatus(
            Long applicationId, LocalDate weekStart, com.citu.ojt.timesheet.domain.TimesheetStatus status);
}
