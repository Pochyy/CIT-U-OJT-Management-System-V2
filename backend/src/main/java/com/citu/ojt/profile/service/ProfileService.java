package com.citu.ojt.profile.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.auth.service.AccountRecoveryService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.coordinator.domain.CoordinatorProfile;
import com.citu.ojt.coordinator.repository.CoordinatorProfileRepository;
import com.citu.ojt.profile.api.ProfileResponse;
import com.citu.ojt.profile.api.ProfileUpdateRequest;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final CoordinatorProfileRepository coordinatorProfileRepository;
    private final AccountRecoveryService accountRecoveryService;
    private final AuditService auditService;

    public ProfileService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            CoordinatorProfileRepository coordinatorProfileRepository,
            AccountRecoveryService accountRecoveryService,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.coordinatorProfileRepository = coordinatorProfileRepository;
        this.accountRecoveryService = accountRecoveryService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(Long userId) {
        User user = requireUser(userId);
        StudentProfile student = studentProfileRepository.findByUser_Id(userId).orElse(null);
        CompanyProfile company = companyProfileRepository.findByUser_Id(userId).orElse(null);
        CoordinatorProfile coordinator = coordinatorProfileRepository.findByUser_Id(userId).orElse(null);
        return toResponse(user, student, company, coordinator);
    }

    @Transactional
    public ProfileResponse update(Long userId, ProfileUpdateRequest request) {
        User user = requireUser(userId);
        StudentProfile student = studentProfileRepository.findByUser_Id(userId).orElse(null);
        CompanyProfile company = companyProfileRepository.findByUser_Id(userId).orElse(null);
        CoordinatorProfile coordinator = coordinatorProfileRepository.findByUser_Id(userId).orElse(null);

        Map<String, Object> before = snapshot(user, student, company, coordinator);

        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());

        switch (user.getRole()) {
            case STUDENT -> updateStudent(user, student, request);
            case COMPANY -> updateCompany(company, request);
            case COORDINATOR -> updateCoordinator(coordinator, request);
            default -> {
                // ADMIN currently has no extra profile fields.
            }
        }

        userRepository.save(user);
        Map<String, Object> after = snapshot(user, student, company, coordinator);
        auditService.record(userId, "PROFILE_UPDATE", "USER", userId, before, after);

        return toResponse(user, student, company, coordinator);
    }

    private void updateStudent(User user, StudentProfile student, ProfileUpdateRequest request) {
        if (student == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "STUDENT_PROFILE_NOT_FOUND",
                    "Student profile not found.");
        }

        student.setProgram(trimToNull(request.program()));
        student.setYearLevel(request.yearLevel());
        student.setDepartment(trimToNull(request.department()));
        student.setPhone(trimToNull(request.phone()));
        studentProfileRepository.save(student);

        if ((user.getEmail() == null || user.getEmail().isBlank())
                && request.email() != null && !request.email().isBlank()) {
            String email = request.email().trim().toLowerCase(Locale.ENGLISH);
            if (userRepository.existsByEmailIgnoreCase(email)) {
                throw new ApiException(HttpStatus.CONFLICT, "ALREADY_EXISTS",
                        "This email is already registered.");
            }
            user.setEmail(email);
            user.setEmailVerifiedAt(null);
            userRepository.save(user);
            accountRecoveryService.sendVerification(user);
        }
    }

    private void updateCompany(CompanyProfile company, ProfileUpdateRequest request) {
        if (company == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "COMPANY_PROFILE_NOT_FOUND",
                    "Company profile not found.");
        }
        if (request.companyName() == null || request.companyName().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "COMPANY_NAME_REQUIRED",
                    "Company name is required.");
        }

        company.setCompanyName(request.companyName().trim());
        company.setIndustry(trimToNull(request.industry()));
        company.setCompanySize(trimToNull(request.companySize()));
        company.setWebsite(trimToNull(request.website()));
        company.setPhone(trimToNull(request.phone()));
        company.setAddress(trimToNull(request.address()));
        company.setAbout(trimToNull(request.about()));
        companyProfileRepository.save(company);
    }

    private void updateCoordinator(CoordinatorProfile coordinator, ProfileUpdateRequest request) {
        if (coordinator == null) {
            return;
        }
        coordinator.setDepartment(trimToNull(request.department()));
        coordinator.setProgram(trimToNull(request.program()));
        coordinatorProfileRepository.save(coordinator);
    }

    private ProfileResponse toResponse(
            User user,
            StudentProfile student,
            CompanyProfile company,
            CoordinatorProfile coordinator
    ) {
        return new ProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getEmailVerifiedAt() != null,
                user.getFirstName(),
                user.getLastName(),
                user.getRole().name(),
                user.getStatus().name(),
                student == null ? null : new ProfileResponse.StudentDetails(
                        student.getId(),
                        student.getStudentNumber(),
                        student.getProgram(),
                        student.getYearLevel(),
                        student.getDepartment(),
                        student.getPhone(),
                        student.getVerificationStatus(),
                        student.getVerifiedAt()
                ),
                company == null ? null : new ProfileResponse.CompanyDetails(
                        company.getId(),
                        company.getCompanyName(),
                        company.getIndustry(),
                        company.getCompanySize(),
                        company.getWebsite(),
                        company.getPhone(),
                        company.getAddress(),
                        company.getAbout(),
                        company.getVerificationStatus(),
                        company.getVerifiedAt(),
                        company.getMoaReference(),
                        company.getMoaValidFrom(),
                        company.getMoaValidUntil()
                ),
                coordinator == null ? null : new ProfileResponse.CoordinatorDetails(
                        coordinator.getId(),
                        coordinator.getEmployeeNumber(),
                        coordinator.getDepartment(),
                        coordinator.getProgram(),
                        coordinator.getOfficeHours(),
                        coordinator.getCampus()
                )
        );
    }

    private Map<String, Object> snapshot(
            User user,
            StudentProfile student,
            CompanyProfile company,
            CoordinatorProfile coordinator
    ) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("firstName", user.getFirstName());
        values.put("lastName", user.getLastName());
        values.put("email", user.getEmail());
        values.put("role", user.getRole().name());

        if (student != null) {
            values.put("studentNumber", student.getStudentNumber());
            values.put("program", student.getProgram());
            values.put("yearLevel", student.getYearLevel());
            values.put("department", student.getDepartment());
            values.put("phone", student.getPhone());
        }
        if (company != null) {
            values.put("companyName", company.getCompanyName());
            values.put("industry", company.getIndustry());
            values.put("companySize", company.getCompanySize());
            values.put("website", company.getWebsite());
            values.put("phone", company.getPhone());
            values.put("address", company.getAddress());
            values.put("about", company.getAbout());
        }
        if (coordinator != null) {
            values.put("employeeNumber", coordinator.getEmployeeNumber());
            values.put("department", coordinator.getDepartment());
            values.put("program", coordinator.getProgram());
        }
        values.values().removeIf(value -> value == null);
        return values;
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND", "Account no longer exists."));
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
