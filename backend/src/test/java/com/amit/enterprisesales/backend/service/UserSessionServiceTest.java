
package com.amit.enterprisesales.backend.service;

import com.amit.enterprisesales.backend.entity.User;
import com.amit.enterprisesales.backend.entity.UserSession;
import com.amit.enterprisesales.backend.repository.UserSessionRepository;
import com.amit.enterprisesales.backend.security.RefreshTokenService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserSessionServiceTest {

    @Mock
    private UserSessionRepository sessionRepository;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private UserSessionService userSessionService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setFullName("Test User");
        user.setEmail("test@example.com");
        user.setPasswordHash("encoded-password");
    }

    @Test
    void createSessionShouldCreateNewSessionAndRevokePreviousSessions() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        String rawToken = "test-refresh-token";

        User testUser = mockUserWithId(userId);

        when(refreshTokenService.generateToken()).thenReturn(rawToken);
        when(refreshTokenService.hashToken(rawToken))
                .thenReturn("hashed-refresh-token");

        when(sessionRepository.save(any(UserSession.class)))
                .thenAnswer(invocation -> {
                    UserSession session = invocation.getArgument(0);
                    return mockSavedSession(session, sessionId);
                });

        UserSessionService.SessionTokens result =
                userSessionService.createSession(testUser);

        assertNotNull(result);
        assertEquals(sessionId, result.sessionId());
        assertEquals(userId, result.userId());
        assertEquals(rawToken, result.refreshToken());

        assertTrue(result.expiresAt().isAfter(OffsetDateTime.now()));
        assertTrue(
                result.absoluteExpiresAt().isAfter(result.expiresAt())
        );

        verify(sessionRepository).revokeActiveSessionsByUserId(
                eq(userId),
                any(OffsetDateTime.class)
        );

        verify(sessionRepository).save(any(UserSession.class));
    }

    @Test
    void rotateRefreshTokenShouldReturnNewTokenWhenSessionIsValid() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        String oldToken = "old-refresh-token";
        String oldHash = "old-hash";
        String newToken = "new-refresh-token";

        OffsetDateTime now = OffsetDateTime.now();

        UserSession session = mock(UserSession.class);

        User mockedUser = mockUserWithId(userId);

        when(session.getId()).thenReturn(sessionId);
        when(session.getUser()).thenReturn(mockedUser);
        when(session.getAbsoluteExpiresAt())
                .thenReturn(now.plusDays(90));

        when(refreshTokenService.hashToken(oldToken)).thenReturn(oldHash);
        when(sessionRepository.findByRefreshTokenHash(oldHash))
                .thenReturn(Optional.of(session));

        when(refreshTokenService.generateToken()).thenReturn(newToken);
        when(refreshTokenService.hashToken(newToken))
                .thenReturn("new-hash");

        when(sessionRepository.rotateRefreshToken(
                eq(oldHash),
                eq("new-hash"),
                any(OffsetDateTime.class),
                any(OffsetDateTime.class)
        )).thenReturn(1);

        Optional<UserSessionService.SessionTokens> result =
                userSessionService.rotateRefreshToken(oldToken);

        assertTrue(result.isPresent());
        assertEquals(newToken, result.get().refreshToken());
        assertEquals(sessionId, result.get().sessionId());
        assertEquals(userId, result.get().userId());
    }

    @Test
    void rotateRefreshTokenShouldFailWhenTokenDoesNotExist() {
        when(refreshTokenService.hashToken("invalid-token"))
                .thenReturn("invalid-hash");

        when(sessionRepository.findByRefreshTokenHash("invalid-hash"))
                .thenReturn(Optional.empty());

        Optional<UserSessionService.SessionTokens> result =
                userSessionService.rotateRefreshToken("invalid-token");

        assertTrue(result.isEmpty());

        verify(sessionRepository, never()).rotateRefreshToken(
                anyString(),
                anyString(),
                any(OffsetDateTime.class),
                any(OffsetDateTime.class)
        );
    }

    @Test
    void rotateRefreshTokenShouldFailWhenAtomicUpdateFails() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        String oldToken = "old-refresh-token";
        String oldHash = "old-hash";

        OffsetDateTime now = OffsetDateTime.now();

        UserSession session = mock(UserSession.class);

        User mockedUser = mockUserWithId(userId);

        when(session.getId()).thenReturn(sessionId);
        when(session.getUser()).thenReturn(mockedUser);
        when(session.getAbsoluteExpiresAt())
                .thenReturn(now.plusDays(90));

        when(refreshTokenService.hashToken(oldToken)).thenReturn(oldHash);
        when(sessionRepository.findByRefreshTokenHash(oldHash))
                .thenReturn(Optional.of(session));

        when(refreshTokenService.generateToken())
                .thenReturn("new-refresh-token");

        when(refreshTokenService.hashToken("new-refresh-token"))
                .thenReturn("new-hash");

        when(sessionRepository.rotateRefreshToken(
                anyString(),
                anyString(),
                any(OffsetDateTime.class),
                any(OffsetDateTime.class)
        )).thenReturn(0);

        Optional<UserSessionService.SessionTokens> result =
                userSessionService.rotateRefreshToken(oldToken);

        assertTrue(result.isEmpty());
    }

    @Test
    void revokeSessionShouldRevokeActiveSession() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        UserSession session = mock(UserSession.class);

        when(sessionRepository.findByIdAndUser_IdAndRevokedAtIsNull(
                sessionId,
                userId
        )).thenReturn(Optional.of(session));

        when(sessionRepository.save(session)).thenReturn(session);

        boolean result = userSessionService.revokeSession(
                sessionId,
                userId
        );

        assertTrue(result);
        verify(session).setRevokedAt(any(OffsetDateTime.class));
        verify(sessionRepository).save(session);
    }

    @Test
    void revokeSessionShouldReturnFalseWhenSessionDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        when(sessionRepository.findByIdAndUser_IdAndRevokedAtIsNull(
                sessionId,
                userId
        )).thenReturn(Optional.empty());

        boolean result = userSessionService.revokeSession(
                sessionId,
                userId
        );

        assertFalse(result);

        verify(sessionRepository, never()).save(any(UserSession.class));
    }

    private User mockUserWithId(UUID userId) {
        User mockedUser = mock(User.class);
        when(mockedUser.getId()).thenReturn(userId);
        return mockedUser;
    }

    private UserSession mockSavedSession(
            UserSession original,
            UUID sessionId
    ) {
        UserSession saved = mock(UserSession.class);

        when(saved.getId()).thenReturn(sessionId);

        return saved;
    }
}
