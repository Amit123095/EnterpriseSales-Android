
package com.amit.enterprisesales.backend.service;

import com.amit.enterprisesales.backend.dto.auth.*;
import com.amit.enterprisesales.backend.entity.User;
import com.amit.enterprisesales.backend.entity.UserRole;
import com.amit.enterprisesales.backend.exception.EmailAlreadyRegisteredException;
import com.amit.enterprisesales.backend.repository.UserRepository;
import com.amit.enterprisesales.backend.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserSessionService userSessionService;


    private User user;
    private UUID userId;
    private UUID sessionId;
    private UserSessionService.SessionTokens sessionTokens;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        sessionId = UUID.randomUUID();

        user = new User();
        user.setFullName("Amit Test");
        user.setEmail("amit@example.com");
        user.setPasswordHash("encoded-password");
        user.setUserRole(UserRole.SALES_REP);
        user.setActive(true);

        ReflectionTestUtils.setField(user, "id", userId);

        sessionTokens = new UserSessionService.SessionTokens(
                sessionId,
                userId,
                "refresh-token",
                OffsetDateTime.now().plusDays(30),
                OffsetDateTime.now().plusDays(90)
        );

        authService = new AuthService(
                userRepository,
                passwordEncoder,
                jwtService,
                userSessionService,
                900000L
        );
    }

    @Test
    void registerShouldCreateNewUser() {
        RegisterRequest request = new RegisterRequest(
                " Amit Test ",
                " AMIT@EXAMPLE.COM ",
                "Password123"
        );

        when(userRepository.existsByEmailIgnoreCase("amit@example.com"))
                .thenReturn(false);
        when(passwordEncoder.encode("Password123"))
                .thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> {
                    User saved = invocation.getArgument(0);
                    return saved;
                });

        RegisterResponse response = authService.register(request);

        assertEquals("Amit Test", response.fullName());
        assertEquals("amit@example.com", response.email());
        assertEquals(UserRole.SALES_REP, response.userRole());
        assertTrue(response.active());

        verify(userRepository).saveAndFlush(any(User.class));
    }

    @Test
    void registerShouldRejectExistingEmail() {
        RegisterRequest request = new RegisterRequest(
                "Amit Test",
                "amit@example.com",
                "Password123"
        );

        when(userRepository.existsByEmailIgnoreCase("amit@example.com"))
                .thenReturn(true);

        assertThrows(
                EmailAlreadyRegisteredException.class,
                () -> authService.register(request)
        );

        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void registerShouldRejectPasswordLongerThan72Utf8Bytes() {
        String longPassword = "a".repeat(73);

        RegisterRequest request = new RegisterRequest(
                "Amit Test",
                "amit@example.com",
                longPassword
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(request)
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void registerShouldHandleDatabaseDuplicateEmail() {
        RegisterRequest request = new RegisterRequest(
                "Amit Test",
                "amit@example.com",
                "Password123"
        );

        when(userRepository.existsByEmailIgnoreCase("amit@example.com"))
                .thenReturn(false);
        when(passwordEncoder.encode("Password123"))
                .thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate"));

        assertThrows(
                EmailAlreadyRegisteredException.class,
                () -> authService.register(request)
        );
    }

    @Test
    void loginShouldReturnTokensForValidCredentials() {
        LoginRequest request = new LoginRequest(
                " AMIT@EXAMPLE.COM ",
                "Password123"
        );

        when(userRepository.findByEmailIgnoreCase("amit@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123", "encoded-password"))
                .thenReturn(true);
        when(userSessionService.createSession(user))
                .thenReturn(sessionTokens);
        when(jwtService.generateToken(
                any(), eq(sessionId), eq("amit@example.com"), eq("SALES_REP")
        )).thenReturn("access-token");

        LoginResponse response = authService.login(request);

        assertEquals("access-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals("Amit Test", response.fullName());
        assertEquals("amit@example.com", response.email());
        assertEquals("SALES_REP", response.role());
        assertEquals(sessionId, response.sessionId());
        assertEquals("refresh-token", response.refreshToken());

        verify(userSessionService).createSession(user);
    }

    @Test
    void loginShouldRejectUnknownEmail() {
        LoginRequest request = new LoginRequest(
                "unknown@example.com",
                "Password123"
        );

        when(userRepository.findByEmailIgnoreCase("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        verifyNoInteractions(userSessionService);
    }

    @Test
    void loginShouldRejectIncorrectPassword() {
        LoginRequest request = new LoginRequest(
                "amit@example.com",
                "WrongPassword"
        );

        when(userRepository.findByEmailIgnoreCase("amit@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPassword", "encoded-password"))
                .thenReturn(false);

        assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        verifyNoInteractions(userSessionService);
    }

    @Test
    void loginShouldRejectInactiveUser() {
        user.setActive(false);

        LoginRequest request = new LoginRequest(
                "amit@example.com",
                "Password123"
        );

        when(userRepository.findByEmailIgnoreCase("amit@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123", "encoded-password"))
                .thenReturn(true);

        assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        verifyNoInteractions(userSessionService);
    }

    @Test
    void refreshShouldReturnNewAccessToken() {
        when(userSessionService.rotateRefreshToken("refresh-token"))
                .thenReturn(Optional.of(sessionTokens));
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));
        when(jwtService.generateToken(
                any(), eq(sessionId), eq("amit@example.com"), eq("SALES_REP")
        )).thenReturn("new-access-token");

        LoginResponse response = authService.refresh("refresh-token");

        assertEquals("new-access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
        assertEquals(sessionId, response.sessionId());
    }

    @Test
    void refreshShouldRejectBlankToken() {
        assertThrows(
                ResponseStatusException.class,
                () -> authService.refresh(" ")
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(userSessionService);
    }

    @Test
    void refreshShouldRejectInvalidToken() {
        when(userSessionService.rotateRefreshToken("invalid-token"))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> authService.refresh("invalid-token")
        );

        verify(userRepository, never()).findById(any());
    }

    @Test
    void refreshShouldRejectMissingUser() {
        when(userSessionService.rotateRefreshToken("refresh-token"))
                .thenReturn(Optional.of(sessionTokens));
        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> authService.refresh("refresh-token")
        );
    }

    @Test
    void refreshShouldRejectInactiveUser() {
        user.setActive(false);

        when(userSessionService.rotateRefreshToken("refresh-token"))
                .thenReturn(Optional.of(sessionTokens));
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        assertThrows(
                ResponseStatusException.class,
                () -> authService.refresh("refresh-token")
        );
    }

    @Test
    void logoutShouldRevokeSession() {
        when(userSessionService.revokeSession(sessionId, userId))
                .thenReturn(true);

        assertDoesNotThrow(
                () -> authService.logout(sessionId, userId)
        );

        verify(userSessionService).revokeSession(sessionId, userId);
    }

    @Test
    void logoutShouldRejectInvalidSession() {
        when(userSessionService.revokeSession(sessionId, userId))
                .thenReturn(false);

        assertThrows(
                ResponseStatusException.class,
                () -> authService.logout(sessionId, userId)
        );
    }

    @Test
    void getCurrentUserShouldReturnUserDetails() {
        when(userRepository.findByEmailIgnoreCase("amit@example.com"))
                .thenReturn(Optional.of(user));

        CurrentUserResponse response =
                authService.getCurrentUser("amit@example.com");

        assertEquals("Amit Test", response.fullName());
        assertEquals("amit@example.com", response.email());
        assertEquals("SALES_REP", response.role());
    }

    @Test
    void getCurrentUserShouldRejectMissingUser() {
        when(userRepository.findByEmailIgnoreCase("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> authService.getCurrentUser("missing@example.com")
        );
    }

    @Test
    void getCurrentUserShouldRejectInactiveUser() {
        user.setActive(false);

        when(userRepository.findByEmailIgnoreCase("amit@example.com"))
                .thenReturn(Optional.of(user));

        assertThrows(
                ResponseStatusException.class,
                () -> authService.getCurrentUser("amit@example.com")
        );
    }
}
