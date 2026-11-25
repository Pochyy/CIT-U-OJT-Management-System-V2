package com.citu.ojt.common.api;

import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Small, authenticated endpoints used to verify that RBAC is enforced end to end.
 */
@RestController
@RequestMapping("/api/v1/portal")
public class PortalAccessController {

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public PortalAccess student(@CurrentUser AuthPrincipal principal) {
        return new PortalAccess("STUDENT", principal.userId());
    }

    @GetMapping("/company")
    @PreAuthorize("hasRole('COMPANY')")
    public PortalAccess company(@CurrentUser AuthPrincipal principal) {
        return new PortalAccess("COMPANY", principal.userId());
    }

    @GetMapping("/coordinator")
    @PreAuthorize("hasRole('COORDINATOR')")
    public PortalAccess coordinator(@CurrentUser AuthPrincipal principal) {
        return new PortalAccess("COORDINATOR", principal.userId());
    }

    public record PortalAccess(String portal, Long userId) {
    }
}
