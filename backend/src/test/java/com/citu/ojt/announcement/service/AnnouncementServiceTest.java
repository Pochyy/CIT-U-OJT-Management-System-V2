package com.citu.ojt.announcement.service;

import com.citu.ojt.announcement.api.AnnouncementRequest;
import com.citu.ojt.announcement.domain.Announcement;
import com.citu.ojt.announcement.domain.AnnouncementAudience;
import com.citu.ojt.announcement.repository.AnnouncementRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
import com.citu.ojt.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AnnouncementServiceTest {

    @Mock
    private AnnouncementRepository announcementRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditService auditService;

    private AnnouncementService announcementService;
    private User coordinator;

    @BeforeEach
    void setUp() {
        announcementService = new AnnouncementService(
                announcementRepository,
                userRepository,
                auditService,
                Clock.fixed(Instant.parse("2026-05-01T00:00:00Z"), ZoneOffset.UTC)
        );

        coordinator = new User();
        coordinator.setId(1L);
        coordinator.setEmail("coordinator@citu.edu");
        coordinator.setFirstName("OJT");
        coordinator.setLastName("Coordinator");
        coordinator.setRole(Role.COORDINATOR);
        coordinator.setStatus(UserStatus.ACTIVE);

        when(userRepository.findById(1L)).thenReturn(Optional.of(coordinator));
        when(announcementRepository.save(any(Announcement.class))).thenAnswer(invocation -> {
            Announcement announcement = invocation.getArgument(0);
            ReflectionTestUtils.setField(announcement, "id", 10L);
            return announcement;
        });
    }

    @Test
    void listsAnnouncementsForStudentAudience() {
        Announcement announcement = new Announcement();
        announcement.setAuthor(coordinator);
        announcement.setTitle("Orientation");
        announcement.setBody("Join us.");
        announcement.setAudience(AnnouncementAudience.ALL);
        announcement.setPublishedAt(LocalDateTime.of(2026, 4, 30, 8, 0));
        when(announcementRepository.findVisible(any(), any())).thenReturn(List.of(announcement));

        var result = announcementService.listForRole(Role.STUDENT);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).title()).isEqualTo("Orientation");
        assertThat(result.get(0).authorName()).isEqualTo("OJT Coordinator");
    }

    @Test
    void createsAnnouncement() {
        var response = announcementService.create(1L, new AnnouncementRequest(
                "Orientation", "Join us.", AnnouncementAudience.STUDENT, null));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.audience()).isEqualTo("STUDENT");
        verify(auditService).record(eq(1L), eq("ANNOUNCEMENT_CREATE"), eq("ANNOUNCEMENT"), eq(10L), any(), anyMap());
    }

    @Test
    void deletesAnnouncement() {
        Announcement announcement = new Announcement();
        announcement.setAuthor(coordinator);
        announcement.setTitle("Old");
        announcement.setBody("Old body");
        announcement.setAudience(AnnouncementAudience.ALL);
        announcement.setPublishedAt(LocalDateTime.of(2026, 4, 1, 0, 0));
        when(announcementRepository.findById(10L)).thenReturn(Optional.of(announcement));

        announcementService.delete(1L, 10L);

        verify(announcementRepository).delete(announcement);
        verify(auditService).record(eq(1L), eq("ANNOUNCEMENT_DELETE"), eq("ANNOUNCEMENT"), eq(10L), any(), any());
    }
}
