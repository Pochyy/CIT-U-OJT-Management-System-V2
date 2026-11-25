package com.citu.ojt.student.repository;

import com.citu.ojt.student.domain.StudentProfile;
import jakarta.persistence.LockModeType;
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
}
