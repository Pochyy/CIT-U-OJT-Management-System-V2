package com.citu.ojt.enrollment.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.enrollment.api.EnrollmentRequest;
import com.citu.ojt.enrollment.domain.EnrollmentStatus;
import com.citu.ojt.enrollment.domain.OjtEnrollment;
import com.citu.ojt.enrollment.repository.OjtEnrollmentRepository;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.term.domain.AcademicTerm;
import com.citu.ojt.term.domain.TermSemester;
import com.citu.ojt.term.repository.AcademicTermRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EnrollmentServiceTest {

    @Mock
    private OjtEnrollmentRepository enrollmentRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private AcademicTermRepository termRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditService auditService;

    private EnrollmentService service;
    private StudentProfile student;
    private AcademicTerm term;

    @BeforeEach
    void setUp() {
        service = new EnrollmentService(
                enrollmentRepository,
                studentProfileRepository,
                termRepository,
                userRepository,
                auditService,
                Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC)
        );
        student = student();
        term = term();
        when(studentProfileRepository.findById(10L)).thenReturn(Optional.of(student));
        when(termRepository.findById(5L)).thenReturn(Optional.of(term));
        when(enrollmentRepository.findByStudent_IdAndTerm_Id(10L, 5L)).thenReturn(Optional.empty());
        when(enrollmentRepository.save(any(OjtEnrollment.class)))
                .thenAnswer(invocation -> {
                    OjtEnrollment enrollment = invocation.getArgument(0);
                    enrollment.setId(100L);
                    return enrollment;
                });
        when(userRepository.getReferenceById(99L)).thenReturn(new User());
    }

    @Test
    void enrollsStudentWithTermDefaults() {
        var response = service.enroll(5L, new EnrollmentRequest(10L, null, null, null), 99L);

        assertThat(response.studentNumber()).isEqualTo("2026-0001");
        assertThat(response.termName()).isEqualTo("OJT 2026-2027");
        assertThat(response.requiredHours()).isEqualByComparingTo("486");
        assertThat(response.status()).isEqualTo("ACTIVE");
        assertThat(response.approvedAt()).isNotNull();
        verify(auditService).record(eq(99L), eq("ENROLLMENT_UPSERT"), eq("OJT_ENROLLMENT"), eq(100L), any(), any());
    }

    @Test
    void createsActiveEnrollmentForActiveTerm() {
        when(termRepository.findFirstByActiveTrue()).thenReturn(Optional.of(term));

        OjtEnrollment enrollment = service.findOrCreateForActiveTerm(student);

        assertThat(enrollment).isNotNull();
        assertThat(enrollment.getTerm()).isEqualTo(term);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(enrollment.getRequiredHours()).isEqualByComparingTo("486");
    }

    private StudentProfile student() {
        User user = new User();
        user.setId(1L);
        user.setRole(Role.STUDENT);
        user.setFirstName("Demo");
        user.setLastName("Student");

        StudentProfile profile = new StudentProfile();
        profile.setId(10L);
        profile.setUser(user);
        profile.setStudentNumber("2026-0001");
        return profile;
    }

    private AcademicTerm term() {
        AcademicTerm value = new AcademicTerm();
        value.setId(5L);
        value.setName("OJT 2026-2027");
        value.setSchoolYear("2026-2027");
        value.setSemester(TermSemester.FIRST);
        value.setStartDate(LocalDate.of(2026, 6, 1));
        value.setEndDate(LocalDate.of(2026, 12, 18));
        value.setRequiredHours(BigDecimal.valueOf(486));
        value.setActive(true);
        return value;
    }
}
