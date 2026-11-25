package com.citu.ojt.leave.api;

import com.citu.ojt.leave.service.LeaveRequestService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/student/leave-requests")
@PreAuthorize("hasRole('STUDENT')")
public class StudentLeaveController {

    private final LeaveRequestService leaveService;

    public StudentLeaveController(LeaveRequestService leaveService) {
        this.leaveService = leaveService;
    }

    @GetMapping
    public ResponseEntity<List<LeaveResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(leaveService.listForStudent(principal.userId()));
    }

    @PostMapping
    public ResponseEntity<LeaveResponse> create(
            @CurrentUser AuthPrincipal principal,
            @Valid @RequestBody LeaveCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(leaveService.create(principal.userId(), request));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<LeaveResponse> cancel(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(leaveService.cancel(principal.userId(), id));
    }
}
