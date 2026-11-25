package com.citu.ojt.placement.api;

import com.citu.ojt.placement.service.PlacementService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/company/placements")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyPlacementController {

    private final PlacementService placementService;

    public CompanyPlacementController(PlacementService placementService) {
        this.placementService = placementService;
    }

    @GetMapping
    public ResponseEntity<List<PlacementResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(placementService.listForCompany(principal.userId()));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<PlacementResponse> update(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody PlacementUpdateRequest request
    ) {
        return ResponseEntity.ok(placementService.update(principal.userId(), id, request));
    }
}
