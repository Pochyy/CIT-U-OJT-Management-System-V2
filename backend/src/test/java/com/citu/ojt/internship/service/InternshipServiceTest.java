package com.citu.ojt.internship.service;

import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.internship.api.InternshipRequest;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.internship.domain.InternshipStatus;
import com.citu.ojt.internship.repository.InternshipRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InternshipServiceTest {

    @Mock
    private InternshipRepository internshipRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private AuditService auditService;

    private InternshipService internshipService;
    private CompanyProfile company;

    @BeforeEach
    void setUp() {
        internshipService = new InternshipService(
                internshipRepository,
                companyProfileRepository,
                applicationRepository,
                auditService,
                Clock.fixed(Instant.parse("2026-03-01T00:00:00Z"), ZoneOffset.UTC)
        );

        User companyUser = new User();
        companyUser.setId(3L);
        companyUser.setEmail("company@example.com");
        companyUser.setRole(Role.COMPANY);
        companyUser.setStatus(UserStatus.ACTIVE);

        company = new CompanyProfile();
        company.setId(1L);
        company.setUser(companyUser);
        company.setCompanyName("Demo Partner Company");
        company.setVerificationStatus("VERIFIED");

        when(companyProfileRepository.findByUser_Id(3L)).thenReturn(Optional.of(company));
        when(internshipRepository.save(any(Internship.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(applicationRepository.countByInternship_Id(any())).thenReturn(0L);
    }

    @Test
    void createsDraftPosting() {
        var response = internshipService.create(3L, request());

        assertThat(response.status()).isEqualTo("DRAFT");
        assertThat(response.totalSlots()).isEqualTo(2);
        assertThat(response.acceptedCount()).isZero();
        assertThat(response.requiredSkills()).contains("Java", "SQL");
        verify(auditService).record(eq(3L), eq("INTERNSHIP_CREATE"), eq("INTERNSHIP"), any(), any(), anyMap());
    }

    @Test
    void blocksUnverifiedCompanyFromPosting() {
        company.setVerificationStatus("PENDING");

        assertThatThrownBy(() -> internshipService.create(3L, request()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void publishesDraftPosting() {
        Internship internship = internship(InternshipStatus.DRAFT);
        when(internshipRepository.findById(10L)).thenReturn(Optional.of(internship));

        var response = internshipService.changeStatus(3L, 10L, InternshipStatus.OPEN);

        assertThat(response.status()).isEqualTo("OPEN");
        assertThat(internship.getStatus()).isEqualTo(InternshipStatus.OPEN);
    }

    @Test
    void rejectsInvalidStatusTransition() {
        Internship internship = internship(InternshipStatus.DRAFT);
        when(internshipRepository.findById(10L)).thenReturn(Optional.of(internship));

        assertThatThrownBy(() -> internshipService.changeStatus(3L, 10L, InternshipStatus.CLOSED))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("INVALID_INTERNSHIP_TRANSITION"));
    }

    @Test
    void cannotDeletePublishedPosting() {
        Internship internship = internship(InternshipStatus.OPEN);
        when(internshipRepository.findById(10L)).thenReturn(Optional.of(internship));

        assertThatThrownBy(() -> internshipService.delete(3L, 10L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("INTERNSHIP_NOT_DRAFT"));
    }

    @Test
    void rejectsDeadlineAfterStartDate() {
        InternshipRequest invalid = new InternshipRequest(
                "Intern", "IT", "Description", List.of("Java"), 2, BigDecimal.valueOf(486),
                "Hybrid", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 10));

        assertThatThrownBy(() -> internshipService.create(3L, invalid))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("INVALID_DATES"));
    }

    private InternshipRequest request() {
        return new InternshipRequest(
                "Software Engineering Intern",
                "Information Technology",
                "Build and test internal tools.",
                List.of("Java", "SQL", "Java"),
                2,
                BigDecimal.valueOf(486),
                "Hybrid",
                LocalDate.of(2026, 4, 1),
                LocalDate.of(2026, 3, 20)
        );
    }

    private Internship internship(InternshipStatus status) {
        Internship internship = new Internship();
        internship.setCompany(company);
        internship.setPositionTitle("Software Engineering Intern");
        internship.setDepartment("IT");
        internship.setDescription("Description");
        internship.setRequiredSkills(List.of("Java"));
        internship.setTotalSlots(2);
        internship.setAcceptedCount(0);
        internship.setRequiredHours(BigDecimal.valueOf(486));
        internship.setWorkSetup("Hybrid");
        internship.setStartDate(LocalDate.of(2026, 4, 1));
        internship.setDeadline(LocalDate.of(2026, 3, 20));
        internship.setStatus(status);
        return internship;
    }
}
