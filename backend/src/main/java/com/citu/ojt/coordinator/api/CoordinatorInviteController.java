package com.citu.ojt.coordinator.api;

import com.citu.ojt.coordinator.service.CoordinatorInviteService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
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
@RequestMapping("/api/v1/coordinator/invites")
public class CoordinatorInviteController {

    private final CoordinatorInviteService inviteService;

    public CoordinatorInviteController(CoordinatorInviteService inviteService) {
        this.inviteService = inviteService;
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<InviteCreated> create(
            @Valid @RequestBody InviteCreateRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inviteService.create(request.email(), principal.userId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<List<InviteView>> list() {
        return ResponseEntity.ok(inviteService.list());
    }
}
