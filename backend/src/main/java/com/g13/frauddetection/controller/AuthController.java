package com.g13.frauddetection.controller;

import com.g13.frauddetection.dto.LoginRequest;
import com.g13.frauddetection.dto.LoginResponse;
import com.g13.frauddetection.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/auth/login
     * 
     * Accepts email + password, runs the full fraud detection pipeline,
     * and returns one of: SUCCESS, MFA_REQUIRED, BLOCKED, INVALID_CREDENTIALS
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletRequest request) {

        log.info("📨 Login request received for: {}", loginRequest.getEmail());

        LoginResponse response = authService.login(loginRequest, request);

        return switch (response.getStatus()) {
            case SUCCESS -> ResponseEntity.ok(response);
            case MFA_REQUIRED -> ResponseEntity.ok(response);
            case BLOCKED -> ResponseEntity.status(403).body(response);
            case INVALID_CREDENTIALS -> ResponseEntity.status(401).body(response);
        };
    }
}
