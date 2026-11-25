package com.citu.ojt.attendance.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.attendance.domain.AttendanceSession;
import com.citu.ojt.attendance.domain.AttendanceStatus;
import com.citu.ojt.attendance.repository.AttendanceRepository;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.internship.domain.InternshipStatus;
import com.citu.ojt.leave.repository.LeaveRequestRepository;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.term.repository.TermHolidayRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DtrPdfServiceTest {

    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private PlacementRepository placementRepository;
    @Mock
    private TermHolidayRepository holidayRepository;
    @Mock
    private LeaveRequestRepository leaveRepository;

    @Test
    void generatesPdfWithAttendanceRows() {
        DtrPdfService service = new DtrPdfService(
                attendanceRepository, placementRepository, holidayRepository, leaveRepository);
        Application application = application();
        AttendanceSession session = new AttendanceSession();
        session.setApplication(application);
        session.setWorkDate(LocalDate.of(2026, 6, 1));
        session.setTimeIn(LocalTime.of(9, 0));
        session.setTimeOut(LocalTime.of(17, 0));
        session.setMinutesWorked(480);
        session.setStatus(AttendanceStatus.PRESENT);

        when(placementRepository.findByApplication_Id(30L)).thenReturn(Optional.empty());
        when(leaveRepository.findByApplication_IdAndStatus(any(), any())).thenReturn(List.of());
        when(attendanceRepository.findByApplication_IdAndWorkDateBetweenOrderByWorkDateAsc(
                30L, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 5)))
                .thenReturn(List.of(session));

        byte[] pdf = service.generate(
                application, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 5));

        assertThat(pdf.length).isGreaterThan(1000);
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
    }

    private Application application() {
        User studentUser = new User();
        studentUser.setId(2L);
        studentUser.setRole(Role.STUDENT);
        studentUser.setFirstName("Demo");
        studentUser.setLastName("Student");

        StudentProfile student = new StudentProfile();
        student.setId(10L);
        student.setUser(studentUser);
        student.setStudentNumber("2026-0001");

        CompanyProfile company = new CompanyProfile();
        company.setId(1L);
        company.setCompanyName("Acme");

        Internship internship = new Internship();
        ReflectionTestUtils.setField(internship, "id", 20L);
        internship.setCompany(company);
        internship.setPositionTitle("Developer Intern");
        internship.setDepartment("IT");
        internship.setDescription("Description");
        internship.setTotalSlots(1);
        internship.setAcceptedCount(1);
        internship.setRequiredHours(BigDecimal.valueOf(486));
        internship.setWorkSetup("Hybrid");
        internship.setStartDate(LocalDate.of(2026, 6, 1));
        internship.setDeadline(LocalDate.of(2026, 5, 20));
        internship.setStatus(InternshipStatus.CLOSED);

        Application application = new Application();
        ReflectionTestUtils.setField(application, "id", 30L);
        application.setStudent(student);
        application.setInternship(internship);
        application.setStatus(com.citu.ojt.application.domain.ApplicationStatus.ACCEPTED);
        return application;
    }
}
