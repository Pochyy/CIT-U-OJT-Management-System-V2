package com.citu.ojt.student.repository;

import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.UserStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {

    Optional<StudentProfile> findByStudentNumber(String studentNumber);

    Optional<StudentProfile> findByUser_Id(Long userId);

    boolean existsByStudentNumber(String studentNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StudentProfile s where s.id = :id")
    Optional<StudentProfile> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = "user")
    @Query(value = """
            select s from StudentProfile s
            where (:q is null
                   or lower(s.studentNumber) like lower(concat('%', :q, '%'))
                   or lower(s.user.firstName) like lower(concat('%', :q, '%'))
                   or lower(s.user.lastName) like lower(concat('%', :q, '%'))
                   or lower(s.user.email) like lower(concat('%', :q, '%'))
                   or lower(s.program) like lower(concat('%', :q, '%')))
              and (:status is null or s.user.status = :status)
              and (:verification is null or s.verificationStatus = :verification)
            order by s.studentNumber asc
            """, countQuery = """
            select count(s) from StudentProfile s
            where (:q is null
                   or lower(s.studentNumber) like lower(concat('%', :q, '%'))
                   or lower(s.user.firstName) like lower(concat('%', :q, '%'))
                   or lower(s.user.lastName) like lower(concat('%', :q, '%'))
                   or lower(s.user.email) like lower(concat('%', :q, '%'))
                   or lower(s.program) like lower(concat('%', :q, '%')))
              and (:status is null or s.user.status = :status)
              and (:verification is null or s.verificationStatus = :verification)
            """)
    Page<StudentProfile> search(
            @Param("q") String q,
            @Param("status") UserStatus status,
            @Param("verification") String verification,
            Pageable pageable
    );
}
