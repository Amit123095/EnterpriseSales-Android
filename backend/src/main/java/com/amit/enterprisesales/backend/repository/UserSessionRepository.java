
package com.amit.enterprisesales.backend.repository;

import com.amit.enterprisesales.backend.entity.UserSession;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepository
        extends JpaRepository<UserSession, UUID> {

    Optional<UserSession> findByRefreshTokenHash(
            String refreshTokenHash
    );

    Optional<UserSession> findByIdAndUser_IdAndRevokedAtIsNull(
            UUID sessionId,
            UUID userId
    );

    @Query("""
        SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
        FROM UserSession s
        WHERE s.id = :sessionId
          AND s.user.id = :userId
          AND s.revokedAt IS NULL
          AND s.expiresAt > :now
          AND s.absoluteExpiresAt > :now
        """)
    boolean existsActiveSession(
            @Param("sessionId") UUID sessionId,
            @Param("userId") UUID userId,
            @Param("now") OffsetDateTime now
    );

    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Query("""
            UPDATE UserSession s
            SET s.refreshTokenHash = :newTokenHash,
                s.lastUsedAt = :now,
                s.expiresAt = :newExpiresAt
            WHERE s.refreshTokenHash = :currentTokenHash
              AND s.revokedAt IS NULL
              AND s.expiresAt > :now
              AND s.absoluteExpiresAt > :now
              AND s.absoluteExpiresAt >= :newExpiresAt
            """)
    int rotateRefreshToken(
            @Param("currentTokenHash") String currentTokenHash,
            @Param("newTokenHash") String newTokenHash,
            @Param("now") OffsetDateTime now,
            @Param("newExpiresAt") OffsetDateTime newExpiresAt
    );

    @Modifying
    @Query("""
            UPDATE UserSession s
            SET s.revokedAt = :revokedAt
            WHERE s.user.id = :userId
              AND s.revokedAt IS NULL
            """)
    int revokeActiveSessionsByUserId(
            @Param("userId") UUID userId,
            @Param("revokedAt") OffsetDateTime revokedAt
    );
}
