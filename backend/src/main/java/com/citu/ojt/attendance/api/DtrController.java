package com.citu.ojt.attendance.api;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.service.DtrPdfService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.service.OjtAccessService;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1")
public class DtrController {

    private final DtrPdfService dtrPdfService;
    private final OjtAccessService accessService;
    private final ApplicationRepository applicationRepository;

    public DtrController(
            DtrPdfService dtrPdfService,
            OjtAccessService accessService,
            ApplicationRepository applicationRepository
    ) {
        this.dtrPdfService = dtrPdfService;
        this.accessService = accessService;
        this.applicationRepository = applicationRepository;
    }

    @GetMapping("/student/attendance/dtr")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<byte[]> studentDtr(
            @CurrentUser AuthPrincipal principal,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        Application application = accessService.requireAcceptedForStudent(principal.userId());
        return pdf(application, from, to);
    }

    @GetMapping("/company/placements/{applicationId}/dtr")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<byte[]> companyDtr(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long applicationId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        CompanyProfile company = accessService.requireCompany(principal.userId());
        Application application = applicationRepository.findWithDetailsById(applicationId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found."));
        accessService.assertCompanyOwns(application, company);
        return pdf(application, from, to);
    }

    @GetMapping("/coordinator/students/{studentId}/dtr")
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<byte[]> coordinatorDtr(
            @PathVariable Long studentId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        Application application = accessService.requireAcceptedForStudentProfile(studentId);
        return pdf(application, from, to);
    }

    private ResponseEntity<byte[]> pdf(Application application, LocalDate from, LocalDate to) {
        byte[] pdf = dtrPdfService.generate(application, from, to);
        String filename = "dtr-" + application.getStudent().getStudentNumber() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(pdf);
    }
}
