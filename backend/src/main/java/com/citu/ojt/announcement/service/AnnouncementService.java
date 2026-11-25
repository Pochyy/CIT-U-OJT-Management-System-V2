package com.citu.ojt.announcement.service;

import com.citu.ojt.announcement.api.AnnouncementRequest;
import com.citu.ojt.announcement.api.AnnouncementResponse;
import com.citu.ojt.announcement.domain.Announcement;
import com.citu.ojt.announcement.domain.AnnouncementAudience;
import com.citu.ojt.announcement.repository.AnnouncementRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    public AnnouncementService(
            AnnouncementRepository announcementRepository,
            UserRepository userRepository,
            AuditService auditService,
            Clock clock
    ) {
        this.announcementRepository = announcementRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> listForRole(Role role) {
        List<AnnouncementAudience> audiences = switch (role) {
            case STUDENT -> List.of(AnnouncementAudience.ALL, AnnouncementAudience.STUDENT);
            case COMPANY -> List.of(AnnouncementAudience.ALL, AnnouncementAudience.COMPANY);
            case COORDINATOR -> List.of(AnnouncementAudience.ALL, AnnouncementAudience.COORDINATOR);
            case ADMIN -> List.of(AnnouncementAudience.values());
        };

        return announcementRepository.findVisible(audiences, LocalDateTime.now(clock)).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> listAll() {
        return announcementRepository.findAllByOrderByPublishedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AnnouncementResponse create(Long authorUserId, AnnouncementRequest request) {
        User author = userRepository.findById(authorUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND",
                        "Your account was not found."));

        Announcement announcement = new Announcement();
        announcement.setAuthor(author);
        announcement.setTitle(request.title().trim());
        announcement.setBody(request.body().trim());
        announcement.setAudience(request.audience());
        announcement.setPublishedAt(LocalDateTime.now(clock));
        announcement.setExpiresAt(request.expiresAt());
        announcement = announcementRepository.save(announcement);

        auditService.record(authorUserId, "ANNOUNCEMENT_CREATE", "ANNOUNCEMENT", announcement.getId(),
                null, Map.of("title", announcement.getTitle(), "audience", announcement.getAudience().name()));

        return toResponse(announcement);
    }

    @Transactional
    public AnnouncementResponse update(Long authorUserId, Long announcementId, AnnouncementRequest request) {
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> notFound());
        announcement.setTitle(request.title().trim());
        announcement.setBody(request.body().trim());
        announcement.setAudience(request.audience());
        announcement.setExpiresAt(request.expiresAt());
        announcement = announcementRepository.save(announcement);

        auditService.record(authorUserId, "ANNOUNCEMENT_UPDATE", "ANNOUNCEMENT", announcement.getId(),
                null, Map.of("title", announcement.getTitle(), "audience", announcement.getAudience().name()));

        return toResponse(announcement);
    }

    @Transactional
    public void delete(Long authorUserId, Long announcementId) {
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> notFound());
        announcementRepository.delete(announcement);
        auditService.record(authorUserId, "ANNOUNCEMENT_DELETE", "ANNOUNCEMENT", announcementId, null, null);
    }

    private AnnouncementResponse toResponse(Announcement announcement) {
        User author = announcement.getAuthor();
        String name = ((author.getFirstName() == null ? "" : author.getFirstName()) + " "
                + (author.getLastName() == null ? "" : author.getLastName())).trim();
        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getTitle(),
                announcement.getBody(),
                announcement.getAudience().name(),
                name.isBlank() ? "OJT Coordinator" : name,
                announcement.getPublishedAt(),
                announcement.getExpiresAt()
        );
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "ANNOUNCEMENT_NOT_FOUND",
                "Announcement was not found.");
    }
}
