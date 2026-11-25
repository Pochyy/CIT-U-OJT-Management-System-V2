package com.citu.ojt.auth.service;

import com.citu.ojt.auth.repository.AccountTokenRepository;
import com.citu.ojt.auth.repository.RefreshTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class RefreshTokenCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenCleanupJob.class);

    private final RefreshTokenRepository refreshTokenRepository;
    private final AccountTokenRepository accountTokenRepository;
    private final Clock clock;

    public RefreshTokenCleanupJob(
            RefreshTokenRepository refreshTokenRepository,
            AccountTokenRepository accountTokenRepository,
            Clock clock
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.accountTokenRepository = accountTokenRepository;
        this.clock = clock;
    }

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purgeExpiredTokens() {
        LocalDateTime now = LocalDateTime.now(clock);
        int removed = refreshTokenRepository.deleteExpired(now);
        int accountTokens = accountTokenRepository.deleteExpired(now);
        if (removed > 0 || accountTokens > 0) {
            log.info("Purged {} expired refresh tokens and {} expired account tokens", removed, accountTokens);
        }
    }
}
