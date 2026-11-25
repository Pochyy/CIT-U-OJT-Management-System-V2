package com.citu.ojt.journal.repository;

import com.citu.ojt.journal.domain.WeeklyJournal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WeeklyJournalRepository extends JpaRepository<WeeklyJournal, Long> {

    Optional<WeeklyJournal> findByApplication_IdAndWeekStart(Long applicationId, LocalDate weekStart);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "reviewedBy"
    })
    List<WeeklyJournal> findByApplication_IdOrderByWeekStartDesc(Long applicationId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "reviewedBy"
    })
    List<WeeklyJournal> findByApplication_Internship_Company_IdOrderByWeekStartDesc(Long companyId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "reviewedBy"
    })
    Optional<WeeklyJournal> findWithDetailsById(Long id);
}
