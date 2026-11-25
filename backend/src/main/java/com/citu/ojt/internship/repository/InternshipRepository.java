package com.citu.ojt.internship.repository;

import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.internship.domain.InternshipStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InternshipRepository extends JpaRepository<Internship, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Internship i where i.id = :id")
    Optional<Internship> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = "company")
    List<Internship> findByCompany_IdOrderByCreatedAtDesc(Long companyId);

    long countByStatus(InternshipStatus status);

    long countByCompany_IdAndStatus(Long companyId, InternshipStatus status);

    @EntityGraph(attributePaths = "company")
    @Query("""
            select i from Internship i
            where i.status = :status
              and i.deadline >= :today
              and (:q is null
                   or lower(i.positionTitle) like lower(concat('%', :q, '%'))
                   or lower(i.company.companyName) like lower(concat('%', :q, '%')))
            order by i.createdAt desc
            """)
    Page<Internship> searchOpen(
            @Param("status") InternshipStatus status,
            @Param("today") LocalDate today,
            @Param("q") String q,
            Pageable pageable
    );
}
