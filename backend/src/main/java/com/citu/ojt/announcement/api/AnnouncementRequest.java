package com.citu.ojt.announcement.api;

import com.citu.ojt.announcement.domain.AnnouncementAudience;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AnnouncementRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 4000) String body,
        @NotNull AnnouncementAudience audience,
        LocalDateTime expiresAt
) {
}
