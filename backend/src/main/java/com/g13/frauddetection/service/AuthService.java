package com.g13.frauddetection.service;

import com.g13.frauddetection.dto.DeviceInfo;
import com.g13.frauddetection.dto.GeoLocationData;
import com.g13.frauddetection.dto.LoginRequest;
import com.g13.frauddetection.dto.LoginResponse;
import com.g13.frauddetection.filter.LoginMetadataFilter;
import com.g13.frauddetection.model.LoginAttempt;
import com.g13.frauddetection.model.User;
import com.g13.frauddetection.repository.BlockedIpRepository;
import com.g13.frauddetection.repository.LoginAttemptRepository;
import com.g13.frauddetection.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Core authentication service.
 * Orchestrates the full login pipeline:
 *   1. Rate limit check (Redis)
 *   2. IP block check
 *   3. Credential validation
 *   4. Metadata capture (IP, geo, device)
 *   5. Login attempt persistence
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final LoginAttemptRepository loginAttemptRepository;
    private final BlockedIpRepository blockedIpRepository;
    private final PasswordEncoder passwordEncoder;
    private final GeoLocationService geoLocationService;
    private final DeviceFingerprintService deviceFingerprintService;
    private final RateLimitService rateLimitService;

    @Transactional
    public LoginResponse login(LoginRequest loginRequest, HttpServletRequest request) {

        // ── Step 1: Extract metadata from the filter ──────────────────────
        String clientIp = (String) request.getAttribute(LoginMetadataFilter.ATTR_CLIENT_IP);
        String userAgent = (String) request.getAttribute(LoginMetadataFilter.ATTR_USER_AGENT);
        LocalDateTime timestamp = (LocalDateTime) request.getAttribute(LoginMetadataFilter.ATTR_TIMESTAMP);

        if (clientIp == null) clientIp = request.getRemoteAddr();
        if (userAgent == null) userAgent = "Unknown";
        if (timestamp == null) timestamp = LocalDateTime.now();

        log.info("═══════════════════════════════════════════");
        log.info("🔐 Processing login for: {}", loginRequest.getEmail());
        log.info("   From IP: {} | UA: {}", clientIp, userAgent);
        log.info("═══════════════════════════════════════════");

        // ── Step 2: Rate limit check (Redis velocity layer) ──────────────
        if (rateLimitService.isRateLimited(clientIp)) {
            log.warn("🚫 IP {} is rate-limited", clientIp);
            saveLoginAttempt(null, clientIp, userAgent, null, null, 100.0, "RATE_LIMITED");
            return LoginResponse.builder()
                    .status(LoginResponse.Status.BLOCKED)
                    .message("Too many login attempts. Please try again later.")
                    .riskScore(100.0)
                    .build();
        }

        // ── Step 3: Check if IP is blocked ───────────────────────────────
        if (blockedIpRepository.isIpCurrentlyBlocked(clientIp, LocalDateTime.now())) {
            log.warn("🚫 IP {} is blocked", clientIp);
            saveLoginAttempt(null, clientIp, userAgent, null, null, 100.0, "IP_BLOCKED");
            return LoginResponse.builder()
                    .status(LoginResponse.Status.BLOCKED)
                    .message("Your IP address has been blocked due to suspicious activity.")
                    .riskScore(100.0)
                    .build();
        }

        // ── Step 4: Record attempt in Redis ──────────────────────────────
        rateLimitService.recordAttempt(clientIp);

        // ── Step 5: Fetch geolocation and device info (async-ready) ──────
        GeoLocationData geoData = geoLocationService.getGeoLocation(clientIp);
        DeviceInfo deviceInfo = deviceFingerprintService.parseUserAgent(userAgent);

        // ── Step 6: Validate credentials ─────────────────────────────────
        Optional<User> userOpt = userRepository.findByEmail(loginRequest.getEmail());

        if (userOpt.isEmpty()) {
            log.warn("❌ User not found: {}", loginRequest.getEmail());
            saveLoginAttempt(null, clientIp, userAgent, geoData, deviceInfo, 0.0, "INVALID_CREDENTIALS");
            return LoginResponse.builder()
                    .status(LoginResponse.Status.INVALID_CREDENTIALS)
                    .message("Invalid email or password.")
                    .riskScore(0.0)
                    .build();
        }

        User user = userOpt.get();

        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPasswordHash())) {
            log.warn("❌ Invalid password for: {}", loginRequest.getEmail());
            saveLoginAttempt(user, clientIp, userAgent, geoData, deviceInfo, 0.0, "INVALID_CREDENTIALS");
            return LoginResponse.builder()
                    .status(LoginResponse.Status.INVALID_CREDENTIALS)
                    .message("Invalid email or password.")
                    .riskScore(0.0)
                    .build();
        }

        // ── Step 7: Successful login — capture everything ────────────────
        log.info("✅ Login successful for: {}", loginRequest.getEmail());
        saveLoginAttempt(user, clientIp, userAgent, geoData, deviceInfo, 0.0, "ALLOWED");

        // Reset rate limit on success
        rateLimitService.resetLimit(clientIp);

        return LoginResponse.builder()
                .status(LoginResponse.Status.SUCCESS)
                .message("Login successful.")
                .riskScore(0.0)
                .token("placeholder-jwt-token") // Will be replaced in Part 2
                .build();
    }

    /**
     * Persists a login attempt with full metadata to the database.
     */
    private void saveLoginAttempt(User user, String clientIp, String userAgent,
                                   GeoLocationData geoData, DeviceInfo deviceInfo,
                                   Double riskScore, String actionTaken) {
        try {
            LoginAttempt attempt = LoginAttempt.builder()
                    .user(user)
                    .ipAddress(clientIp)
                    .userAgent(userAgent)
                    .country(geoData != null ? geoData.getCountry() : null)
                    .city(geoData != null ? geoData.getCity() : null)
                    .latitude(geoData != null ? geoData.getLatitude() : null)
                    .longitude(geoData != null ? geoData.getLongitude() : null)
                    .deviceType(deviceInfo != null ? deviceInfo.getDeviceType() : null)
                    .browser(deviceInfo != null ? deviceInfo.getBrowser() : null)
                    .riskScore(riskScore)
                    .actionTaken(actionTaken)
                    .build();

            loginAttemptRepository.save(attempt);
            log.info("💾 Login attempt saved: IP={}, Action={}, Risk={}", clientIp, actionTaken, riskScore);
        } catch (Exception e) {
            log.error("Failed to save login attempt: {}", e.getMessage());
        }
    }
}
