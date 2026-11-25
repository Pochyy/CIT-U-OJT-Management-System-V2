package com.citu.ojt.auth.repository;

import com.citu.ojt.auth.domain.AccountToken;
import com.citu.ojt.auth.domain.AccountTokenPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface AccountTokenRepository extends JpaRepository<AccountToken, Long> {

    Optional<AccountToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("""
            update AccountToken t
            set t.usedAt = :usedAt
            where t.user.id = :userId and t.purpose = :purpose and t.usedAt is null
            """)
    int invalidateOutstanding(
            @Param("userId") Long userId,
            @Param("purpose") AccountTokenPurpose purpose,
            @Param("usedAt") LocalDateTime usedAt
    );

    @Modifying
    @Query("delete from AccountToken t where t.expiresAt < :cutoff")
    int deleteExpired(@Param("cutoff") LocalDateTime cutoff);
}
