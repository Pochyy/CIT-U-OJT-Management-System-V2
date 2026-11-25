package com.citu.ojt.auth.repository;

import com.citu.ojt.auth.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findByFamilyId(String familyId);

    List<RefreshToken> findByUser_IdAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(
            Long userId,
            LocalDateTime now
    );

    @Modifying
    @Query("""
            update RefreshToken r
            set r.revokedAt = :revokedAt
            where r.familyId = :familyId and r.revokedAt is null
            """)
    int revokeFamily(@Param("familyId") String familyId, @Param("revokedAt") LocalDateTime revokedAt);

    @Modifying
    @Query("""
            update RefreshToken r
            set r.revokedAt = :revokedAt
            where r.user.id = :userId and r.revokedAt is null
            """)
    int revokeAllForUser(@Param("userId") Long userId, @Param("revokedAt") LocalDateTime revokedAt);

    @Modifying
    @Query("""
            update RefreshToken r
            set r.revokedAt = :revokedAt
            where r.user.id = :userId and r.familyId <> :familyId and r.revokedAt is null
            """)
    int revokeOtherFamilies(
            @Param("userId") Long userId,
            @Param("familyId") String familyId,
            @Param("revokedAt") LocalDateTime revokedAt
    );

    @Modifying
    @Query("delete from RefreshToken r where r.expiresAt < :cutoff")
    int deleteExpired(@Param("cutoff") LocalDateTime cutoff);
}
