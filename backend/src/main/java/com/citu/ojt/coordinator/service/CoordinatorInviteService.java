package com.citu.ojt.coordinator.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.security.Tokens;
import com.citu.ojt.coordinator.api.InviteCreated;
import com.citu.ojt.coordinator.api.InviteView;
import com.citu.ojt.coordinator.domain.CoordinatorInvite;
import com.citu.ojt.coordinator.repository.CoordinatorInviteRepository;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CoordinatorInviteService {

    private static final int INVITE_VALID_DAYS = 7;

    private final CoordinatorInviteRepository inviteRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    public CoordinatorInviteService(
            CoordinatorInviteRepository inviteRepository,
            UserRepository userRepository,
            AuditService auditService,
            Clock clock
    ) {
        this.inviteRepository = inviteRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public InviteCreated create(String email, Long inviterUserId) {
        String normalized = email.trim().toLowerCase(Locale.ENGLISH);

        if (userRepository.existsByEmailIgnoreCase(normalized)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_EXISTS",
                    "An account with this email already exists.");
        }
        if (inviteRepository.existsByEmailIgnoreCaseAndUsedAtIsNull(normalized)) {
            throw new ApiException(HttpStatus.CONFLICT, "INVITE_PENDING",
                    "A pending invite already exists for this email.");
        }

        String rawToken = Tokens.randomToken();
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime expiresAt = now.plusDays(INVITE_VALID_DAYS);

        CoordinatorInvite invite = new CoordinatorInvite();
        invite.setEmail(normalized);
        invite.setTokenHash(Tokens.sha256(rawToken));
        invite.setInvitedBy(userRepository.getReferenceById(inviterUserId));
        invite.setExpiresAt(expiresAt);
        inviteRepository.save(invite);

        auditService.record(inviterUserId, "INVITE_COORDINATOR", "COORDINATOR_INVITE", invite.getId(),
                null, Map.of("email", normalized, "expiresAt", expiresAt.toString()));

        return new InviteCreated(normalized, rawToken, expiresAt);
    }

    @Transactional(readOnly = true)
    public List<InviteView> list() {
        LocalDateTime now = LocalDateTime.now(clock);
        return inviteRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(invite -> new InviteView(
                        invite.getId(),
                        invite.getEmail(),
                        inviteStatus(invite, now),
                        invite.getExpiresAt(),
                        invite.getUsedAt(),
                        invite.getCreatedAt()
                ))
                .toList();
    }

    private String inviteStatus(CoordinatorInvite invite, LocalDateTime now) {
        if (invite.getUsedAt() != null) {
            return "USED";
        }
        return invite.getExpiresAt().isAfter(now) ? "PENDING" : "EXPIRED";
    }
}
