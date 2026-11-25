package com.citu.ojt.supervisor.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.supervisor.api.CompanySupervisorRequest;
import com.citu.ojt.supervisor.api.CompanySupervisorResponse;
import com.citu.ojt.supervisor.domain.CompanySupervisor;
import com.citu.ojt.supervisor.repository.CompanySupervisorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CompanySupervisorService {

    private final CompanySupervisorRepository supervisorRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final AuditService auditService;

    public CompanySupervisorService(
            CompanySupervisorRepository supervisorRepository,
            CompanyProfileRepository companyProfileRepository,
            AuditService auditService
    ) {
        this.supervisorRepository = supervisorRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<CompanySupervisorResponse> list(Long companyUserId) {
        CompanyProfile company = requireCompany(companyUserId);
        return supervisorRepository.findByCompany_IdOrderByLastNameAscFirstNameAsc(company.getId())
                .stream()
                .map(CompanySupervisorResponse::from)
                .toList();
    }

    @Transactional
    public CompanySupervisorResponse create(Long companyUserId, CompanySupervisorRequest request) {
        CompanyProfile company = requireCompany(companyUserId);
        String email = normalizeEmail(request.email());
        if (supervisorRepository.existsByCompany_IdAndEmailIgnoreCase(company.getId(), email)) {
            throw conflict();
        }

        CompanySupervisor supervisor = new CompanySupervisor();
        supervisor.setCompany(company);
        apply(supervisor, request, email);
        supervisor = supervisorRepository.save(supervisor);

        auditService.record(companyUserId, "SUPERVISOR_CREATE", "COMPANY_SUPERVISOR", supervisor.getId(),
                null, snapshot(supervisor));
        return CompanySupervisorResponse.from(supervisor);
    }

    @Transactional
    public CompanySupervisorResponse update(
            Long companyUserId,
            Long supervisorId,
            CompanySupervisorRequest request
    ) {
        CompanyProfile company = requireCompany(companyUserId);
        CompanySupervisor supervisor = supervisorRepository
                .findByIdAndCompany_Id(supervisorId, company.getId())
                .orElseThrow(() -> notFound());

        String email = normalizeEmail(request.email());
        if (supervisorRepository.existsByCompany_IdAndEmailIgnoreCaseAndIdNot(
                company.getId(), email, supervisorId)) {
            throw conflict();
        }

        Map<String, Object> before = snapshot(supervisor);
        apply(supervisor, request, email);
        supervisor = supervisorRepository.save(supervisor);

        auditService.record(companyUserId, "SUPERVISOR_UPDATE", "COMPANY_SUPERVISOR", supervisor.getId(),
                before, snapshot(supervisor));
        return CompanySupervisorResponse.from(supervisor);
    }

    @Transactional
    public void delete(Long companyUserId, Long supervisorId) {
        CompanyProfile company = requireCompany(companyUserId);
        CompanySupervisor supervisor = supervisorRepository
                .findByIdAndCompany_Id(supervisorId, company.getId())
                .orElseThrow(() -> notFound());

        supervisorRepository.delete(supervisor);
        auditService.record(companyUserId, "SUPERVISOR_DELETE", "COMPANY_SUPERVISOR", supervisorId,
                snapshot(supervisor), null);
    }

    private void apply(CompanySupervisor supervisor, CompanySupervisorRequest request, String email) {
        supervisor.setFirstName(request.firstName().trim());
        supervisor.setLastName(request.lastName().trim());
        supervisor.setEmail(email);
        supervisor.setPhone(trimToNull(request.phone()));
        supervisor.setPosition(trimToNull(request.position()));
    }

    private Map<String, Object> snapshot(CompanySupervisor supervisor) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("firstName", supervisor.getFirstName());
        values.put("lastName", supervisor.getLastName());
        values.put("email", supervisor.getEmail());
        values.put("phone", supervisor.getPhone());
        values.put("position", supervisor.getPosition());
        values.values().removeIf(value -> value == null);
        return values;
    }

    private CompanyProfile requireCompany(Long userId) {
        return companyProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "COMPANY_NOT_FOUND", "Company profile was not found."));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ENGLISH);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ApiException conflict() {
        return new ApiException(HttpStatus.CONFLICT, "SUPERVISOR_EMAIL_EXISTS",
                "A supervisor with this email already exists for your company.");
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "SUPERVISOR_NOT_FOUND",
                "Company supervisor was not found.");
    }
}
