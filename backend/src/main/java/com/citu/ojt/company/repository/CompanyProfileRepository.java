package com.citu.ojt.company.repository;

import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.user.domain.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CompanyProfileRepository extends JpaRepository<CompanyProfile, Long> {

    Optional<CompanyProfile> findByUser_Id(Long userId);

    long countByVerificationStatus(String verificationStatus);

    @EntityGraph(attributePaths = "user")
    @Query(value = """
            select c from CompanyProfile c
            where (:q is null
                   or lower(c.companyName) like lower(concat('%', :q, '%'))
                   or lower(c.industry) like lower(concat('%', :q, '%'))
                   or lower(c.user.email) like lower(concat('%', :q, '%')))
              and (:status is null or c.user.status = :status)
              and (:verification is null or c.verificationStatus = :verification)
            order by c.companyName asc
            """, countQuery = """
            select count(c) from CompanyProfile c
            where (:q is null
                   or lower(c.companyName) like lower(concat('%', :q, '%'))
                   or lower(c.industry) like lower(concat('%', :q, '%'))
                   or lower(c.user.email) like lower(concat('%', :q, '%')))
              and (:status is null or c.user.status = :status)
              and (:verification is null or c.verificationStatus = :verification)
            """)
    Page<CompanyProfile> search(
            @Param("q") String q,
            @Param("status") UserStatus status,
            @Param("verification") String verification,
            Pageable pageable
    );
}
