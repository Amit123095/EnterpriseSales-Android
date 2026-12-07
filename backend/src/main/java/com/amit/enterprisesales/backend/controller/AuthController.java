package com.amit.enterprisesales.backend.controller;

import com.amit.enterprisesales.backend.dto.auth.CurrentUserResponse;
import com.amit.enterprisesales.backend.dto.auth.LoginRequest;
import com.amit.enterprisesales.backend.dto.auth.LoginResponse;
import com.amit.enterprisesales.backend.dto.auth.RefreshTokenRequest;
import com.amit.enterprisesales.backend.dto.auth.RegisterRequest;
import com.amit.enterprisesales.backend.dto.auth.RegisterResponse;
import com.amit.enterprisesales.backend.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.amit.enterprisesales.backend.dto.auth.LogoutRequest;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        RegisterResponse response = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        LoginResponse response =
                authService.refresh(request.refreshToken());

        return ResponseEntity.ok(response);
    }


    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody LogoutRequest request,
            Authentication authentication
    ) {
        UUID userId = (UUID) authentication.getDetails();

        authService.logout(
                request.sessionId(),
                userId
        );

        return ResponseEntity.noContent().build();
    }


    @GetMapping("/me")
    public ResponseEntity<CurrentUserResponse> getCurrentUser(
            Authentication authentication
    ) {
        CurrentUserResponse response =
                authService.getCurrentUser(authentication.getName());

        return ResponseEntity.ok(response);
    }
}
