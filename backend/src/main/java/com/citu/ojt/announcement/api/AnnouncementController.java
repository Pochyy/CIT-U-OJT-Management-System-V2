package com.citu.ojt.announcement.api;

import com.citu.ojt.announcement.service.AnnouncementService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/announcements")
@PreAuthorize("isAuthenticated()")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    public ResponseEntity<List<AnnouncementResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(announcementService.listForRole(principal.role()));
    }
}
