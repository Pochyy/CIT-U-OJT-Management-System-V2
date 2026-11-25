package com.citu.ojt.timesheet.api;

import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import com.citu.ojt.timesheet.service.TimesheetService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/company")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyTimesheetController {

    private final TimesheetService timesheetService;

    public CompanyTimesheetController(TimesheetService timesheetService) {
        this.timesheetService = timesheetService;
    }

    @GetMapping("/timesheets")
    public ResponseEntity<List<TimesheetResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(timesheetService.listForCompany(principal.userId()));
    }

    @GetMapping("/timesheets/{id}")
    public ResponseEntity<TimesheetDetailResponse> detail(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(timesheetService.detailForCompany(principal.userId(), id));
    }

    @PostMapping("/timesheets/{id}/review")
    public ResponseEntity<TimesheetResponse> review(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody TimesheetReviewRequest request
    ) {
        return ResponseEntity.ok(timesheetService.review(principal.userId(), id, request));
    }

    @PatchMapping("/attendance/{sessionId}")
    public ResponseEntity<AttendanceSessionResponse> correctAttendance(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long sessionId,
            @Valid @RequestBody AttendanceCorrectionRequest request
    ) {
        return ResponseEntity.ok(timesheetService.correctAttendance(
                principal.userId(), sessionId, request));
    }
}
