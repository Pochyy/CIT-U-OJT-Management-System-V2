package com.citu.ojt.dashboard.api;

import com.citu.ojt.dashboard.service.DashboardService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentDashboardResponse> student(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(dashboardService.student(principal.userId()));
    }

    @GetMapping("/company")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<CompanyDashboardResponse> company(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(dashboardService.company(principal.userId()));
    }

    @GetMapping("/coordinator")
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<CoordinatorDashboardResponse> coordinator() {
        return ResponseEntity.ok(dashboardService.coordinator());
    }
}
