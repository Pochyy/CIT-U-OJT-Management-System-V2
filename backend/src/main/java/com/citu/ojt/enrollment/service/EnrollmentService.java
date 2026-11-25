package com.citu.ojt.enrollment.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.enrollment.api.EnrollmentRequest;
import com.citu.ojt.enrollment.api.EnrollmentResponse;
import com.citu.ojt.enrollment.domain.EnrollmentStatus;
import com.citu.ojt.enrollment.domain.OjtEnrollment;
import com.citu.ojt.enrollment.repository.OjtEnrollmentRepository;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.term.domain.AcademicTerm;
import com.citu.ojt.term.repository.AcademicTermRepository;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EnrollmentService {

    private final OjtEnrollmentRepository enrollmentRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final AcademicTermRepository termRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    public EnrollmentService(
            OjtEnrollmentRepository enrollmentRepository,
            StudentProfileRepository studentProfileRepository,
            AcademicTermRepository termRepository,
            UserRepository userRepository,
            AuditService auditService,
            Clock clock
    ) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.termRepository = termRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public EnrollmentResponse enroll(Long termId, EnrollmentRequest request, Long actorId) {
        AcademicTerm term = termRepository.findById(termId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "TERM_NOT_FOUND", "Academic term not found."));
        StudentProfile student = studentProfileRepository.findById(request.studentId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "Student profile not found."));

        OjtEnrollment enrollment = enrollmentRepository
                .findByStudent_IdAndTerm_Id(student.getId(), term.getId())
                .orElseGet(OjtEnrollment::new);
        String before = enrollment.getId() == null ? null : enrollment.getStatus().name();

        if (enrollment.getId() == null) {
            enrollment.setStudent(student);
            enrollment.setTerm(term);
            enrollment.setEnrolledAt(LocalDateTime.now(clock));
        }

        BigDecimal requiredHours = request.requiredHours() == null
                ? term.getRequiredHours()
                : request.requiredHours();
        EnrollmentStatus status = request.status() == null
                ? EnrollmentStatus.ACTIVE
                : request.status();

        enrollment.setRequiredHours(requiredHours);
        enrollment.setStatus(status);
        enrollment.setNotes(request.notes() == null || request.notes().isBlank()
                ? null
                : request.notes().trim());
        if (status == EnrollmentStatus.ACTIVE) {
            enrollment.setApprovedAt(LocalDateTime.now(clock));
            enrollment.setApprovedBy(userRepository.getReferenceById(actorId));
        }
        enrollment = enrollmentRepository.save(enrollment);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("studentId", student.getId());
        after.put("termId", term.getId());
        after.put("status", status.name());
        after.put("requiredHours", requiredHours);
        auditService.record(actorId, "ENROLLMENT_UPSERT", "OJT_ENROLLMENT", enrollment.getId(),
                before == null ? null : Map.of("status", before), after);

        return EnrollmentResponse.from(enrollment);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> listForTerm(Long termId) {
        if (!termRepository.existsById(termId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "TERM_NOT_FOUND", "Academic term not found.");
        }
        return enrollmentRepository.findByTerm_IdOrderByStudent_StudentNumberAsc(termId).stream()
                .map(EnrollmentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EnrollmentResponse currentForStudent(Long studentId) {
        return enrollmentRepository
                .findFirstByStudent_IdAndStatusOrderByEnrolledAtDesc(studentId, EnrollmentStatus.ACTIVE)
                .map(EnrollmentResponse::from)
                .orElse(null);
    }

    @Transactional
    public OjtEnrollment findOrCreateForActiveTerm(StudentProfile student) {
        AcademicTerm term = termRepository.findFirstByActiveTrue().orElse(null);
        if (term == null) {
            return null;
        }

        OjtEnrollment existing = enrollmentRepository
                .findByStudent_IdAndTerm_Id(student.getId(), term.getId())
                .orElse(null);
        if (existing != null) {
            return existing;
        }

        OjtEnrollment enrollment = new OjtEnrollment();
        enrollment.setStudent(student);
        enrollment.setTerm(term);
        enrollment.setRequiredHours(term.getRequiredHours());
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment.setEnrolledAt(LocalDateTime.now(clock));
        enrollment.setApprovedAt(LocalDateTime.now(clock));
        return enrollmentRepository.save(enrollment);
    }
}
