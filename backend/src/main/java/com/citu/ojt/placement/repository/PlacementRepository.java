package com.citu.ojt.placement.repository;

import com.citu.ojt.placement.domain.Placement;
import com.citu.ojt.placement.domain.PlacementStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlacementRepository extends JpaRepository<Placement, Long> {

    Optional<Placement> findByApplication_Id(Long applicationId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "enrollment",
            "enrollment.term",
            "supervisor"
    })
    @Query("select p from Placement p where p.id = :id")
    Optional<Placement> findWithDetailsById(@Param("id") Long id);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "enrollment",
            "enrollment.term",
            "supervisor"
    })
    List<Placement> findByApplication_Internship_Company_IdOrderByCreatedAtDesc(Long companyId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "enrollment",
            "enrollment.term",
            "supervisor"
    })
    List<Placement> findByApplication_Student_IdOrderByCreatedAtDesc(Long studentId);

    long countByStatus(PlacementStatus status);

    long countByApplication_Internship_Company_IdAndStatus(Long companyId, PlacementStatus status);
}
