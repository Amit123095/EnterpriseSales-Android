package com.amit.enterprisesales.backend.service;

import com.amit.enterprisesales.backend.dto.auth.CurrentUserResponse;
import com.amit.enterprisesales.backend.dto.auth.LoginRequest;
import com.amit.enterprisesales.backend.dto.auth.LoginResponse;
import com.amit.enterprisesales.backend.dto.auth.RegisterRequest;
import com.amit.enterprisesales.backend.dto.auth.RegisterResponse;
import com.amit.enterprisesales.backend.entity.User;
import com.amit.enterprisesales.backend.entity.UserRole;
import com.amit.enterprisesales.backend.exception.EmailAlreadyRegisteredException;
import com.amit.enterprisesales.backend.repository.UserRepository;
import com.amit.enterprisesales.backend.security.JwtService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Locale;


@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserSessionService userSessionService;
    private final long jwtExpirationMs;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            UserSessionService userSessionService,
            @Value("${security.jwt.expiration-ms}") long jwtExpirationMs
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userSessionService = userSessionService;
        this.jwtExpirationMs = jwtExpirationMs;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Password cannot exceed 72 UTF-8 bytes"
            );
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyRegisteredException(
                    "An account with this email already exists"
            );
        }

        User user = new User();

        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setUserRole(UserRole.SALES_REP);
        user.setActive(true);

        try {
            User savedUser = userRepository.saveAndFlush(user);

            return new RegisterResponse(
                    savedUser.getId(),
                    savedUser.getFullName(),
                    savedUser.getEmail(),
                    savedUser.getUserRole(),
                    savedUser.isActive(),
                    savedUser.getCreatedAt()
            );

        } catch (DataIntegrityViolationException exception) {
            throw new EmailAlreadyRegisteredException(
                    "An account with this email already exists"
            );
        }
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> unauthorized(
                        "Invalid email or password"
                ));

        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        );

        if (!passwordMatches || !user.isActive()) {
            throw unauthorized("Invalid email or password");
        }

        UserSessionService.SessionTokens sessionTokens =
                userSessionService.createSession(user);

        return createLoginResponse(user, sessionTokens);
    }

    @Transactional
    public LoginResponse refresh(String refreshToken) {

        if (refreshToken == null || refreshToken.isBlank()) {
            throw unauthorized("Refresh token is required");
        }

        UserSessionService.SessionTokens sessionTokens =
                userSessionService.rotateRefreshToken(refreshToken)
                        .orElseThrow(() -> unauthorized(
                                "Refresh token is invalid, expired, or revoked"
                        ));

        User user = userRepository.findById(sessionTokens.userId())
                .orElseThrow(() -> unauthorized(
                        "User account not found"
                ));

        if (!user.isActive()) {
            throw unauthorized("User account is inactive");
        }

        return createLoginResponse(user, sessionTokens);
    }

    private LoginResponse createLoginResponse(
            User user,
            UserSessionService.SessionTokens sessionTokens
    ) {
        String accessToken = jwtService.generateToken(
                user.getId(),
                sessionTokens.sessionId(),
                user.getEmail(),
                user.getUserRole().name()
        );

        long refreshExpiresIn = Math.max(
                0,
                Duration.between(
                        OffsetDateTime.now(),
                        sessionTokens.expiresAt()
                ).getSeconds()
        );

        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtExpirationMs / 1000,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getUserRole().name(),
                sessionTokens.sessionId(),
                sessionTokens.refreshToken(),
                refreshExpiresIn
        );
    }


    @Transactional
    public void logout(
            java.util.UUID sessionId,
            java.util.UUID userId
    ) {
        boolean revoked = userSessionService.revokeSession(
                sessionId,
                userId
        );

        if (!revoked) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Session is invalid or already revoked"
            );
        }
    }


    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(String email) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> unauthorized(
                        "User account not found"
                ));

        if (!user.isActive()) {
            throw unauthorized("User account is inactive");
        }

        return new CurrentUserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getUserRole().name()
        );
    }

    private ResponseStatusException unauthorized(String message) {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                message
        );
    }
}
