package com.citu.ojt.auth.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.auth.api.InviteDetails;
import com.citu.ojt.auth.api.RegisterCompanyRequest;
import com.citu.ojt.auth.api.RegisterCoordinatorRequest;
import com.citu.ojt.auth.api.RegisterStudentRequest;
import com.citu.ojt.auth.api.UserSummary;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.security.Tokens;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.coordinator.domain.CoordinatorInvite;
import com.citu.ojt.coordinator.domain.CoordinatorProfile;
import com.citu.ojt.coordinator.repository.CoordinatorInviteRepository;
import com.citu.ojt.coordinator.repository.CoordinatorProfileRepository;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;

@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final CoordinatorProfileRepository coordinatorProfileRepository;
    private final CoordinatorInviteRepository coordinatorInviteRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final AccountRecoveryService accountRecoveryService;
    private final AuditService auditService;
    private final Clock clock;

    public RegistrationService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            CoordinatorProfileRepository coordinatorProfileRepository,
            CoordinatorInviteRepository coordinatorInviteRepository,
            PasswordEncoder passwordEncoder,
            PasswordPolicy passwordPolicy,
            AccountRecoveryService accountRecoveryService,
            AuditService auditService,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.coordinatorProfileRepository = coordinatorProfileRepository;
        this.coordinatorInviteRepository = coordinatorInviteRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.accountRecoveryService = accountRecoveryService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public UserSummary registerStudent(RegisterStudentRequest request) {
        requireMatchingPasswords(request.password(), request.confirmPassword());
        passwordPolicy.validate(request.password());

        String studentNumber = request.studentNumber().trim();
        if (studentProfileRepository.existsByStudentNumber(studentNumber)) {
            throw conflict("This Student ID is already registered.");
        }

        String email = normalizeOptionalEmail(request.email());
        if (email != null && userRepository.existsByEmailIgnoreCase(email)) {
            throw conflict("This email is already registered.");
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.STUDENT);
        user.setStatus(UserStatus.PENDING_VERIFICATION);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user = userRepository.save(user);

        StudentProfile student = new StudentProfile();
        student.setUser(user);
        student.setStudentNumber(studentNumber);
        student.setProgram(valueOrDefault(request.program(), "BS Information Technology"));
        student.setYearLevel(request.yearLevel() == null ? 4 : request.yearLevel());
        student.setDepartment(valueOrDefault(request.department(), "College of Computer Studies"));
        student.setPhone(request.phone());
        student.setVerificationStatus("PENDING");
        studentProfileRepository.save(student);

        if (email != null) {
            accountRecoveryService.sendVerification(user);
        }

        auditService.record(null, "REGISTER_STUDENT", "USER", user.getId(), null,
                Map.of("role", "STUDENT", "studentNumber", studentNumber));

        return UserSummary.from(user, student, null);
    }

    @Transactional
    public UserSummary registerCompany(RegisterCompanyRequest request) {
        requireMatchingPasswords(request.password(), request.confirmPassword());
        passwordPolicy.validate(request.password());

        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw conflict("This email is already registered.");
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.COMPANY);
        user.setStatus(UserStatus.PENDING_VERIFICATION);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user = userRepository.save(user);

        CompanyProfile company = new CompanyProfile();
        company.setUser(user);
        company.setCompanyName(request.companyName().trim());
        company.setPhone(request.phone());
        company.setAddress(request.address());
        company.setVerificationStatus("PENDING");
        company = companyProfileRepository.save(company);

        accountRecoveryService.sendVerification(user);

        auditService.record(null, "REGISTER_COMPANY", "USER", user.getId(), null,
                Map.of("role", "COMPANY", "companyName", company.getCompanyName()));

        return UserSummary.from(user, null, company);
    }

    @Transactional
    public UserSummary registerCoordinator(RegisterCoordinatorRequest request) {
        requireMatchingPasswords(request.password(), request.confirmPassword());
        passwordPolicy.validate(request.password());

        CoordinatorInvite invite = coordinatorInviteRepository
                .findByTokenHash(Tokens.sha256(request.inviteToken().trim()))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST, "INVALID_INVITE", "This coordinator invite is invalid."));

        LocalDateTime now = LocalDateTime.now(clock);
        if (invite.getUsedAt() != null) {
            throw new ApiException(HttpStatus.GONE, "INVITE_USED", "This coordinator invite has already been used.");
        }
        if (!invite.getExpiresAt().isAfter(now)) {
            throw new ApiException(HttpStatus.GONE, "INVITE_EXPIRED", "This coordinator invite has expired.");
        }

        String email = normalizeEmail(invite.getEmail());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw conflict("This email is already registered.");
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.COORDINATOR);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerifiedAt(now);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user = userRepository.save(user);

        CoordinatorProfile coordinator = new CoordinatorProfile();
        coordinator.setUser(user);
        coordinator.setEmployeeNumber(request.employeeNumber());
        coordinator.setDepartment(request.department());
        coordinator.setProgram(request.program());
        coordinatorProfileRepository.save(coordinator);

        invite.setUsedAt(now);
        invite.setUsedBy(user);
        coordinatorInviteRepository.save(invite);

        auditService.record(null, "REGISTER_COORDINATOR", "USER", user.getId(), null,
                Map.of("role", "COORDINATOR", "email", email));

        return UserSummary.from(user, null, null);
    }

    @Transactional(readOnly = true)
    public InviteDetails validateInvite(String token) {
        CoordinatorInvite invite = coordinatorInviteRepository
                .findByTokenHash(Tokens.sha256(token.trim()))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST, "INVALID_INVITE", "This coordinator invite is invalid."));

        LocalDateTime now = LocalDateTime.now(clock);
        if (invite.getUsedAt() != null) {
            throw new ApiException(HttpStatus.GONE, "INVITE_USED", "This coordinator invite has already been used.");
        }
        if (!invite.getExpiresAt().isAfter(now)) {
            throw new ApiException(HttpStatus.GONE, "INVITE_EXPIRED", "This coordinator invite has expired.");
        }

        return new InviteDetails(invite.getEmail(), invite.getExpiresAt());
    }

    private void requireMatchingPasswords(String password, String confirmPassword) {
        if (!password.equals(confirmPassword)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "Passwords do not match.");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ENGLISH);
    }

    private String normalizeOptionalEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return normalizeEmail(email);
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, "ALREADY_EXISTS", message);
    }
}
