package com.citu.ojt.student.repository;

import com.citu.ojt.student.domain.StudentProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {

    Optional<StudentProfile> findByStudentNumber(String studentNumber);

    Optional<StudentProfile> findByUser_Id(Long userId);

    boolean existsByStudentNumber(String studentNumber);
}
