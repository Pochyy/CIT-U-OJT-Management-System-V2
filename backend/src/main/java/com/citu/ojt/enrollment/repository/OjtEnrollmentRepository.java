package com.citu.ojt.enrollment.repository;

import com.citu.ojt.enrollment.domain.EnrollmentStatus;
import com.citu.ojt.enrollment.domain.OjtEnrollment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OjtEnrollmentRepository extends JpaRepository<OjtEnrollment, Long> {

    Optional<OjtEnrollment> findByStudent_IdAndTerm_Id(Long studentId, Long termId);

    @EntityGraph(attributePaths = {"student", "student.user", "term"})
    Optional<OjtEnrollment> findFirstByStudent_IdAndStatusOrderByEnrolledAtDesc(
            Long studentId, EnrollmentStatus status);

    @EntityGraph(attributePaths = {"student", "student.user", "term"})
    List<OjtEnrollment> findByTerm_IdOrderByStudent_StudentNumberAsc(Long termId);

    @EntityGraph(attributePaths = {"student", "student.user", "term"})
    List<OjtEnrollment> findByStudent_IdOrderByEnrolledAtDesc(Long studentId);

    long countByStatus(EnrollmentStatus status);
}
