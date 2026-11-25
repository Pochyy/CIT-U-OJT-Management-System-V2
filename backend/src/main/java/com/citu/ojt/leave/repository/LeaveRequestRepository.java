package com.citu.ojt.leave.repository;

import com.citu.ojt.leave.domain.LeaveRequest;
import com.citu.ojt.leave.domain.LeaveStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "reviewedBy"
    })
    List<LeaveRequest> findByApplication_IdOrderByStartDateDesc(Long applicationId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "reviewedBy"
    })
    List<LeaveRequest> findByApplication_Internship_Company_IdOrderByCreatedAtDesc(Long companyId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "reviewedBy"
    })
    List<LeaveRequest> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "reviewedBy"
    })
    Optional<LeaveRequest> findWithDetailsById(Long id);

    List<LeaveRequest> findByApplication_IdAndStatus(Long applicationId, LeaveStatus status);

    boolean existsByApplication_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long applicationId,
            List<LeaveStatus> statuses,
            LocalDate endDate,
            LocalDate startDate
    );
}
