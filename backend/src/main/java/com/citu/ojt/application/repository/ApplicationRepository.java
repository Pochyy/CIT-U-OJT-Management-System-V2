package com.citu.ojt.application.repository;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @EntityGraph(attributePaths = {"student", "student.user", "internship", "internship.company"})
    Optional<Application> findFirstByStudent_IdAndStatusOrderByDecidedAtDesc(
            Long studentId, ApplicationStatus status);

    @EntityGraph(attributePaths = {"student", "student.user", "internship", "internship.company"})
    List<Application> findByStatusOrderByDecidedAtDesc(ApplicationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Application a where a.id = :id")
    Optional<Application> findByIdForUpdate(@Param("id") Long id);

    boolean existsByStudent_IdAndInternship_Id(Long studentId, Long internshipId);

    boolean existsByStudent_IdAndStatus(Long studentId, ApplicationStatus status);

    long countByInternship_Id(Long internshipId);

    long countByStatus(ApplicationStatus status);

    long countByInternship_Company_IdAndStatus(Long companyId, ApplicationStatus status);
}
