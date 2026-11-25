package com.citu.ojt.timesheet.api;

import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import com.citu.ojt.timesheet.service.TimesheetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/student/timesheets")
@PreAuthorize("hasRole('STUDENT')")
public class StudentTimesheetController {

    private final TimesheetService timesheetService;

    public StudentTimesheetController(TimesheetService timesheetService) {
        this.timesheetService = timesheetService;
    }

    @GetMapping
    public ResponseEntity<List<TimesheetResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(timesheetService.listForStudent(principal.userId()));
    }

    @PostMapping
    public ResponseEntity<TimesheetResponse> submit(
            @CurrentUser AuthPrincipal principal,
            @Valid @RequestBody TimesheetSubmitRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(timesheetService.submit(principal.userId(), request));
    }
}
