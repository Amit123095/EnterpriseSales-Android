
package com.amit.enterprisesales.backend.service;

import com.amit.enterprisesales.backend.entity.User;
import com.amit.enterprisesales.backend.entity.UserSession;
import com.amit.enterprisesales.backend.repository.UserSessionRepository;
import com.amit.enterprisesales.backend.security.RefreshTokenService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserSessionService {

    private static final long IDLE_EXPIRY_DAYS = 30;
    private static final long ABSOLUTE_EXPIRY_DAYS = 90;

    private final UserSessionRepository sessionRepository;
    private final RefreshTokenService refreshTokenService;

    public UserSessionService(
            UserSessionRepository sessionRepository,
            RefreshTokenService refreshTokenService
    ) {
        this.sessionRepository = sessionRepository;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public SessionTokens createSession(User user) {

        OffsetDateTime now = OffsetDateTime.now();

        // Revoke any previous session for this user.
        sessionRepository.revokeActiveSessionsByUserId(
                user.getId(),
                now
        );

        String refreshToken = refreshTokenService.generateToken();

        OffsetDateTime absoluteExpiry =
                now.plusDays(ABSOLUTE_EXPIRY_DAYS);

        OffsetDateTime idleExpiry =
                now.plusDays(IDLE_EXPIRY_DAYS);

        UserSession session = new UserSession();

        session.setUser(user);
        session.setRefreshTokenHash(
                refreshTokenService.hashToken(refreshToken)
        );
        session.setExpiresAt(idleExpiry);
        session.setAbsoluteExpiresAt(absoluteExpiry);

        UserSession savedSession = sessionRepository.save(session);

        return new SessionTokens(
                savedSession.getId(),
                user.getId(),
                refreshToken,
                idleExpiry,
                absoluteExpiry
        );
    }

    @Transactional
    public Optional<SessionTokens> rotateRefreshToken(
            String currentRefreshToken
    ) {
        String currentHash =
                refreshTokenService.hashToken(currentRefreshToken);

        Optional<UserSession> sessionOptional =
                sessionRepository.findByRefreshTokenHash(currentHash);

        if (sessionOptional.isEmpty()) {
            return Optional.empty();
        }

        UserSession session = sessionOptional.get();

        UUID sessionId = session.getId();
        UUID userId = session.getUser().getId();
        OffsetDateTime absoluteExpiresAt = session.getAbsoluteExpiresAt();

        OffsetDateTime now = OffsetDateTime.now();

        OffsetDateTime newExpiry =
                now.plusDays(IDLE_EXPIRY_DAYS);

        if (newExpiry.isAfter(session.getAbsoluteExpiresAt())) {
            newExpiry = session.getAbsoluteExpiresAt();
        }

        String newRefreshToken =
                refreshTokenService.generateToken();

        String newHash =
                refreshTokenService.hashToken(newRefreshToken);

        int updated = sessionRepository.rotateRefreshToken(
                currentHash,
                newHash,
                now,
                newExpiry
        );

        if (updated != 1) {
            return Optional.empty();
        }

        return Optional.of(
                new SessionTokens(
                        sessionId,
                        userId,
                        newRefreshToken,
                        newExpiry,
                        absoluteExpiresAt
                )
        );
    }

    @Transactional
    public boolean revokeSession(UUID sessionId, UUID userId) {

        Optional<UserSession> sessionOptional =
                sessionRepository
                        .findByIdAndUser_IdAndRevokedAtIsNull(
                                sessionId,
                                userId
                        );

        if (sessionOptional.isEmpty()) {
            return false;
        }

        UserSession session = sessionOptional.get();

        session.setRevokedAt(OffsetDateTime.now());

        sessionRepository.save(session);

        return true;
    }

    public record SessionTokens(
            UUID sessionId,
            UUID userId,
            String refreshToken,
            OffsetDateTime expiresAt,
            OffsetDateTime absoluteExpiresAt
    ) {
    }
}
