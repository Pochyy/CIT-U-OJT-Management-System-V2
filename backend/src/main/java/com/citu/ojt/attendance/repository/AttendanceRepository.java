package com.citu.ojt.attendance.repository;

import com.citu.ojt.attendance.domain.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<AttendanceSession, Long> {

    Optional<AttendanceSession> findByApplication_IdAndWorkDate(Long applicationId, LocalDate workDate);

    List<AttendanceSession> findByApplication_IdOrderByWorkDateAsc(Long applicationId);

    List<AttendanceSession> findByApplication_IdAndWorkDateBetweenOrderByWorkDateAsc(
            Long applicationId, LocalDate from, LocalDate to);

    List<AttendanceSession> findByWorkDateBetweenOrderByWorkDateAsc(LocalDate from, LocalDate to);
}
