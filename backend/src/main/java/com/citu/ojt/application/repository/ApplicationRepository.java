package com.citu.ojt.application.repository;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    @EntityGraph(attributePaths = {"student", "student.user", "internship", "internship.company"})
    List<Application> findByStudent_IdOrderByAppliedAtDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "student.user", "internship", "internship.company"})
    List<Application> findByInternship_Company_IdOrderByAppliedAtDesc(Long companyId);

    @EntityGraph(attributePaths = {"student", "student.user", "internship", "internship.company"})
    List<Application> findByInternship_Company_IdAndStatusOrderByAppliedAtDesc(
            Long companyId, ApplicationStatus status);

    @EntityGraph(attributePaths = {"student", "student.user", "internship", "internship.company"})
    Optional<Application> findWithDetailsById(Long id);

    boolean existsByStudent_IdAndInternship_Id(Long studentId, Long internshipId);

    boolean existsByStudent_IdAndStatus(Long studentId, ApplicationStatus status);

    long countByInternship_Id(Long internshipId);
}
