package com.g13.frauddetection.controller;

import com.g13.frauddetection.model.LoginAttempt;
import com.g13.frauddetection.repository.LoginAttemptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Temporary admin endpoint to view raw login attempt data.
 * Useful during development to verify the pipeline is capturing metadata correctly.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final LoginAttemptRepository loginAttemptRepository;

    @GetMapping("/login-attempts")
    public ResponseEntity<List<LoginAttempt>> getRecentAttempts() {
        List<LoginAttempt> attempts = loginAttemptRepository.findTop10ByOrderByTimestampDesc();
        return ResponseEntity.ok(attempts);
    }

    @GetMapping("/login-attempts/all")
    public ResponseEntity<List<LoginAttempt>> getAllAttempts() {
        List<LoginAttempt> attempts = loginAttemptRepository.findAll();
        return ResponseEntity.ok(attempts);
    }
}
