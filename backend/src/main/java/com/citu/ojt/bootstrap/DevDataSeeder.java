package com.citu.ojt.bootstrap;

import com.citu.ojt.common.config.AppProperties;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.coordinator.domain.CoordinatorProfile;
import com.citu.ojt.coordinator.repository.CoordinatorProfileRepository;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
import com.citu.ojt.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final AppProperties properties;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final CoordinatorProfileRepository coordinatorProfileRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(
            AppProperties properties,
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            CoordinatorProfileRepository coordinatorProfileRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.coordinatorProfileRepository = coordinatorProfileRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppProperties.Seed seed = properties.seed();
        if (!seed.enabled()) {
            return;
        }

        seedCoordinator(seed);
        seedStudent(seed);
        seedCompany(seed);
    }

    private void seedCoordinator(AppProperties.Seed seed) {
        if (isBlank(seed.coordinatorEmail()) || isBlank(seed.coordinatorPassword())) {
            return;
        }
        if (userRepository.findByEmailIgnoreCase(seed.coordinatorEmail()).isPresent()) {
            return;
        }

        User user = createUser(
                seed.coordinatorEmail(),
                seed.coordinatorPassword(),
                Role.COORDINATOR,
                "OJT",
                "Coordinator"
        );

        CoordinatorProfile coordinator = new CoordinatorProfile();
        coordinator.setUser(user);
        coordinator.setEmployeeNumber("COORD-0001");
        coordinator.setDepartment("College of Computer Studies");
        coordinator.setProgram("Bachelor of Science in Information Technology");
        coordinator.setOfficeHours("Mon-Fri, 08:00-17:00");
        coordinator.setCampus("CIT-U Main Campus");
        coordinatorProfileRepository.save(coordinator);

        log.info("Seeded dev coordinator account: {}", seed.coordinatorEmail());
    }

    private void seedStudent(AppProperties.Seed seed) {
        if (isBlank(seed.studentNumber()) || isBlank(seed.studentPassword())) {
            return;
        }

        var existing = studentProfileRepository.findByStudentNumber(seed.studentNumber());
        if (existing.isPresent()) {
            User user = existing.get().getUser();
            if ((user.getEmail() == null || user.getEmail().isBlank())
                    && !isBlank(seed.studentEmail())
                    && !userRepository.existsByEmailIgnoreCase(seed.studentEmail())) {
                user.setEmail(seed.studentEmail());
                user.setEmailVerifiedAt(LocalDateTime.now());
                userRepository.save(user);
                log.info("Backfilled dev student email: {}", seed.studentEmail());
            }
            return;
        }

        User user = createUser(seed.studentEmail(), seed.studentPassword(), Role.STUDENT, "Demo", "Student");

        StudentProfile student = new StudentProfile();
        student.setUser(user);
        student.setStudentNumber(seed.studentNumber());
        student.setProgram("BS Information Technology");
        student.setYearLevel(4);
        student.setDepartment("College of Computer Studies");
        student.setPhone("+63 917 000 0001");
        studentProfileRepository.save(student);

        log.info("Seeded dev student account: {}", seed.studentNumber());
    }

    private void seedCompany(AppProperties.Seed seed) {
        if (isBlank(seed.companyEmail()) || isBlank(seed.companyPassword())) {
            return;
        }
        if (userRepository.findByEmailIgnoreCase(seed.companyEmail()).isPresent()) {
            return;
        }

        User user = createUser(
                seed.companyEmail(),
                seed.companyPassword(),
                Role.COMPANY,
                "Demo",
                "Company"
        );

        CompanyProfile company = new CompanyProfile();
        company.setUser(user);
        company.setCompanyName("Demo Partner Company");
        company.setIndustry("Information Technology");
        company.setCompanySize("50-200");
        company.setWebsite("https://example.com");
        company.setPhone("+63 32 000 0000");
        company.setAddress("Cebu IT Park, Cebu City");
        company.setAbout("Dev seed company used for local verification.");
        company.setVerificationStatus("VERIFIED");
        companyProfileRepository.save(company);

        log.info("Seeded dev company account: {}", seed.companyEmail());
    }

    private User createUser(String email, String rawPassword, Role role, String firstName, String lastName) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerifiedAt(LocalDateTime.now());
        user.setFirstName(firstName);
        user.setLastName(lastName);
        return userRepository.save(user);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
