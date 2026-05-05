package com.g13.frauddetection.controller;

import com.g13.frauddetection.dto.LoginResponse;
import com.g13.frauddetection.dto.OtpRequest;
import com.g13.frauddetection.service.OtpService;
import com.g13.frauddetection.util.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class OtpController {

    private final OtpService otpService;
    private final JwtUtil jwtUtil;

    /**
     * POST /api/auth/verify-otp
     *
     * Accepts { sessionToken, otp } and completes the MFA login flow.
     * - Valid OTP → returns JWT token (login complete)
     * - Invalid OTP → increments attempt count, blocks after 3 wrong tries
     * - Expired/missing → returns error
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<LoginResponse> verifyOtp(@Valid @RequestBody OtpRequest otpRequest) {

        String sessionToken = otpRequest.getSessionToken();
        String otpCode = otpRequest.getOtp();

        log.info("🔐 OTP verification request — session: {}", sessionToken);

        // Check if already blocked (3+ wrong attempts)
        if (otpService.isBlocked(sessionToken)) {
            log.warn("🚫 OTP verification blocked — too many attempts for session: {}", sessionToken);
            return ResponseEntity.status(403).body(
                    LoginResponse.builder()
                            .status(LoginResponse.Status.BLOCKED)
                            .message("Too many failed attempts. Please login again to get a new code.")
                            .reasons(List.of("Maximum OTP verification attempts exceeded"))
                            .build()
            );
        }

        // Attempt to verify
        String email = otpService.verifyOtp(sessionToken, otpCode);

        if (email != null) {
            // ✅ OTP valid — generate JWT and complete login
            String token = jwtUtil.generateToken(email);

            log.info("✅ OTP verified — login complete for: {}", email);

            return ResponseEntity.ok(
                    LoginResponse.builder()
                            .status(LoginResponse.Status.SUCCESS)
                            .message("Identity verified. Login successful.")
                            .token(token)
                            .userName(email.split("@")[0]) // Use email prefix as name
                            .build()
            );
        } else {
            // ❌ Invalid OTP — increment attempts
            int attemptCount = otpService.incrementAttempt(sessionToken);
            int remaining = otpService.getRemainingAttempts(sessionToken);

            if (remaining <= 0) {
                log.warn("🚫 OTP max attempts reached for session: {}", sessionToken);
                return ResponseEntity.status(403).body(
                        LoginResponse.builder()
                                .status(LoginResponse.Status.BLOCKED)
                                .message("Too many failed attempts. Please login again to get a new code.")
                                .reasons(List.of("Maximum OTP verification attempts exceeded"))
                                .build()
                );
            }

            log.warn("❌ Invalid OTP — {} attempts remaining for session: {}", remaining, sessionToken);
            return ResponseEntity.status(401).body(
                    LoginResponse.builder()
                            .status(LoginResponse.Status.INVALID_CREDENTIALS)
                            .message(String.format("Invalid code. %d attempt%s remaining.",
                                    remaining, remaining == 1 ? "" : "s"))
                            .build()
            );
        }
    }
}
