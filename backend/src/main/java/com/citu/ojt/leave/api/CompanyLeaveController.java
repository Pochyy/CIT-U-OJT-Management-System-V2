package com.citu.ojt.leave.api;

import com.citu.ojt.leave.service.LeaveRequestService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/company/leave-requests")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyLeaveController {

    private final LeaveRequestService leaveService;

    public CompanyLeaveController(LeaveRequestService leaveService) {
        this.leaveService = leaveService;
    }

    @GetMapping
    public ResponseEntity<List<LeaveResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(leaveService.listForCompany(principal.userId()));
    }

    @PostMapping("/{id}/review")
    public ResponseEntity<LeaveResponse> review(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody LeaveReviewRequest request
    ) {
        return ResponseEntity.ok(leaveService.reviewForCompany(principal.userId(), id, request));
    }
}
