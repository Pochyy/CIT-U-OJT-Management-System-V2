package com.citu.ojt.placement.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.api.StudentAttendanceSummary;
import com.citu.ojt.attendance.service.AttendanceService;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.enrollment.domain.OjtEnrollment;
import com.citu.ojt.enrollment.service.EnrollmentService;
import com.citu.ojt.placement.api.PlacementResponse;
import com.citu.ojt.placement.api.PlacementUpdateRequest;
import com.citu.ojt.placement.domain.Placement;
import com.citu.ojt.placement.domain.PlacementStatus;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.supervisor.domain.CompanySupervisor;
import com.citu.ojt.supervisor.repository.CompanySupervisorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PlacementService {

    private final PlacementRepository placementRepository;
    private final ApplicationRepository applicationRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final CompanySupervisorRepository supervisorRepository;
    private final EnrollmentService enrollmentService;
    private final AttendanceService attendanceService;
    private final AuditService auditService;
    private final Clock clock;

    public PlacementService(
            PlacementRepository placementRepository,
            ApplicationRepository applicationRepository,
            CompanyProfileRepository companyProfileRepository,
            CompanySupervisorRepository supervisorRepository,
            EnrollmentService enrollmentService,
            AttendanceService attendanceService,
            AuditService auditService,
            Clock clock
    ) {
        this.placementRepository = placementRepository;
        this.applicationRepository = applicationRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.supervisorRepository = supervisorRepository;
        this.enrollmentService = enrollmentService;
        this.attendanceService = attendanceService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public Placement ensureForAcceptedApplication(Application application, Long actorId) {
        return placementRepository.findByApplication_Id(application.getId())
                .orElseGet(() -> {
                    OjtEnrollment enrollment = enrollmentService
                            .findOrCreateForActiveTerm(application.getStudent());

                    Placement placement = new Placement();
                    placement.setApplication(application);
                    placement.setEnrollment(enrollment);
                    placement.setStartDate(application.getInternship().getStartDate());
                    placement.setStatus(PlacementStatus.ACTIVE);
                    placement = placementRepository.save(placement);

                    Map<String, Object> after = new LinkedHashMap<>();
                    after.put("applicationId", application.getId());
                    after.put("studentId", application.getStudent().getId());
                    after.put("startDate", placement.getStartDate().toString());
                    after.put("status", placement.getStatus().name());
                    auditService.record(actorId, "PLACEMENT_CREATE", "PLACEMENT", placement.getId(),
                            null, after);
                    return placement;
                });
    }

    @Transactional
    public List<PlacementResponse> listForCompany(Long companyUserId) {
        CompanyProfile company = requireCompany(companyUserId);

        for (Application application : applicationRepository
                .findByInternship_Company_IdAndStatusOrderByAppliedAtDesc(
                        company.getId(), ApplicationStatus.ACCEPTED)) {
            if (placementRepository.findByApplication_Id(application.getId()).isEmpty()) {
                ensureForAcceptedApplication(application, companyUserId);
            }
        }

        return placementRepository
                .findByApplication_Internship_Company_IdOrderByCreatedAtDesc(company.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PlacementResponse currentForStudent(Long studentId) {
        List<Placement> placements = placementRepository
                .findByApplication_Student_IdOrderByCreatedAtDesc(studentId);
        Placement selected = placements.stream()
                .filter(placement -> placement.getStatus() == PlacementStatus.ACTIVE)
                .findFirst()
                .orElse(placements.isEmpty() ? null : placements.get(0));
        return selected == null ? null : toResponse(selected);
    }

    @Transactional
    public PlacementResponse update(Long companyUserId, Long placementId, PlacementUpdateRequest request) {        CompanyProfile company = requireCompany(companyUserId);
        Placement placement = placementRepository.findWithDetailsById(placementId)
                .orElseThrow(() -> notFound());

        if (!placement.getApplication().getInternship().getCompany().getId().equals(company.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "PLACEMENT_FORBIDDEN",
                    "This placement does not belong to your company.");
        }

        Map<String, Object> before = snapshot(placement);

        CompanySupervisor supervisor = null;
        if (request.supervisorId() != null) {
            supervisor = supervisorRepository
                    .findByIdAndCompany_Id(request.supervisorId(), company.getId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUPERVISOR_NOT_FOUND",
                            "Company supervisor was not found."));
        }

        LocalDate endDate = request.endDate();
        if (request.status() == PlacementStatus.COMPLETED && endDate == null) {
            endDate = LocalDate.now(clock);
        }
        if (endDate != null && endDate.isBefore(placement.getStartDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PLACEMENT_DATES",
                    "The placement end date must be on or after the start date.");
        }

        placement.setSupervisor(supervisor);
        placement.setEndDate(endDate);
        placement.setStatus(request.status());
        placement = placementRepository.save(placement);

        auditService.record(companyUserId, "PLACEMENT_UPDATE", "PLACEMENT", placement.getId(),
                before, snapshot(placement));
        return toResponse(placement);
    }

    private PlacementResponse toResponse(Placement placement) {
        StudentAttendanceSummary progress = attendanceService
                .progressForStudent(placement.getApplication().getStudent().getId());
        return PlacementResponse.from(placement, progress);
    }

    private CompanyProfile requireCompany(Long userId) {
        return companyProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "COMPANY_NOT_FOUND", "Company profile was not found."));
    }

    private Map<String, Object> snapshot(Placement placement) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("status", placement.getStatus().name());
        values.put("endDate", placement.getEndDate() == null ? null : placement.getEndDate().toString());
        values.put("supervisorId",
                placement.getSupervisor() == null ? null : placement.getSupervisor().getId());
        values.values().removeIf(value -> value == null);
        return values;
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "PLACEMENT_NOT_FOUND", "Placement was not found.");
    }
}
