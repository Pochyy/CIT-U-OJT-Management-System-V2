package com.citu.ojt.supervisor.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.supervisor.api.CompanySupervisorRequest;
import com.citu.ojt.supervisor.domain.CompanySupervisor;
import com.citu.ojt.supervisor.repository.CompanySupervisorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CompanySupervisorServiceTest {

    private static final CompanySupervisorRequest REQUEST = new CompanySupervisorRequest(
            "Jane", "Doe", "JANE@EXAMPLE.COM", "+63 900 000 0000", "Engineering Manager");

    @Mock
    private CompanySupervisorRepository supervisorRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private AuditService auditService;

    private CompanySupervisorService service;
    private CompanyProfile company;

    @BeforeEach
    void setUp() {
        service = new CompanySupervisorService(
                supervisorRepository, companyProfileRepository, auditService);
        company = new CompanyProfile();
        company.setId(7L);
        when(companyProfileRepository.findByUser_Id(3L)).thenReturn(Optional.of(company));
        when(supervisorRepository.save(any(CompanySupervisor.class)))
                .thenAnswer(invocation -> {
                    CompanySupervisor supervisor = invocation.getArgument(0);
                    supervisor.setId(11L);
                    return supervisor;
                });
    }

    @Test
    void createsSupervisorWithNormalizedEmail() {
        when(supervisorRepository.existsByCompany_IdAndEmailIgnoreCase(7L, "jane@example.com"))
                .thenReturn(false);

        var response = service.create(3L, REQUEST);

        assertThat(response.id()).isEqualTo(11L);
        assertThat(response.email()).isEqualTo("jane@example.com");
        verify(auditService).record(eq(3L), eq("SUPERVISOR_CREATE"), eq("COMPANY_SUPERVISOR"), eq(11L), any(), any());
    }

    @Test
    void rejectsDuplicateEmail() {
        when(supervisorRepository.existsByCompany_IdAndEmailIgnoreCase(7L, "jane@example.com"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.create(3L, REQUEST))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("SUPERVISOR_EMAIL_EXISTS"));
    }

    @Test
    void updatesOwnedSupervisor() {
        CompanySupervisor supervisor = new CompanySupervisor();
        supervisor.setId(11L);
        supervisor.setCompany(company);
        supervisor.setFirstName("Old");
        supervisor.setLastName("Name");
        supervisor.setEmail("old@example.com");
        when(supervisorRepository.findByIdAndCompany_Id(11L, 7L)).thenReturn(Optional.of(supervisor));
        when(supervisorRepository.existsByCompany_IdAndEmailIgnoreCaseAndIdNot(
                7L, "jane@example.com", 11L)).thenReturn(false);

        var response = service.update(3L, 11L, REQUEST);

        assertThat(response.firstName()).isEqualTo("Jane");
        assertThat(response.email()).isEqualTo("jane@example.com");
        verify(auditService).record(eq(3L), eq("SUPERVISOR_UPDATE"), eq("COMPANY_SUPERVISOR"), eq(11L), any(), any());
    }

    @Test
    void deletesOwnedSupervisor() {
        CompanySupervisor supervisor = new CompanySupervisor();
        supervisor.setId(11L);
        supervisor.setCompany(company);
        supervisor.setFirstName("Jane");
        supervisor.setLastName("Doe");
        supervisor.setEmail("jane@example.com");
        when(supervisorRepository.findByIdAndCompany_Id(11L, 7L)).thenReturn(Optional.of(supervisor));

        service.delete(3L, 11L);

        verify(supervisorRepository).delete(supervisor);
        verify(auditService).record(eq(3L), eq("SUPERVISOR_DELETE"), eq("COMPANY_SUPERVISOR"), eq(11L), any(), any());
    }
}
