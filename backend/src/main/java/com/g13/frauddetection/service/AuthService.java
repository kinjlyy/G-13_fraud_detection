package com.g13.frauddetection.service;

import com.g13.frauddetection.dto.DeviceInfo;
import com.g13.frauddetection.dto.GeoLocationData;
import com.g13.frauddetection.dto.LoginRequest;
import com.g13.frauddetection.dto.LoginResponse;
import com.g13.frauddetection.dto.RiskResult;
import com.g13.frauddetection.filter.LoginMetadataFilter;
import com.g13.frauddetection.model.BlockedIp;
import com.g13.frauddetection.model.KnownDevice;
import com.g13.frauddetection.model.LoginAttempt;
import com.g13.frauddetection.model.User;
import com.g13.frauddetection.repository.BlockedIpRepository;
import com.g13.frauddetection.repository.KnownDeviceRepository;
import com.g13.frauddetection.repository.LoginAttemptRepository;
import com.g13.frauddetection.repository.UserRepository;
import com.g13.frauddetection.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Core authentication service.
 * Orchestrates the full login pipeline:
 *   1. Rate limit check (Redis)
 *   2. IP block check
 *   3. Credential validation
 *   4. Metadata capture (IP, geo, device)
 *   5. ▶ RISK ENGINE EVALUATION ◀
 *   6. Action enforcement (ALLOW / MFA / BLOCK)
 *   7. Login attempt persistence
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final LoginAttemptRepository loginAttemptRepository;
    private final BlockedIpRepository blockedIpRepository;
    private final KnownDeviceRepository knownDeviceRepository;
    private final PasswordEncoder passwordEncoder;
    private final GeoLocationService geoLocationService;
    private final DeviceFingerprintService deviceFingerprintService;
    private final RateLimitService rateLimitService;
    private final VelocityService velocityService;
    private final RiskEngineService riskEngineService;
    private final EmailService emailService;
    private final JwtUtil jwtUtil;
    private final OtpService otpService;

    @Value("${risk.block.duration-minutes}")
    private int blockDurationMinutes;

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
            saveLoginAttempt(null, clientIp, userAgent, null, null, 100.0, "RATE_LIMITED", "Rate limit exceeded");
            return LoginResponse.builder()
                    .status(LoginResponse.Status.BLOCKED)
                    .message("Too many login attempts. Please try again later.")
                    .riskScore(100.0)
                    .reasons(List.of("Rate limit exceeded — too many requests from this IP"))
                    .build();
        }

        // ── Step 3: Check if IP is blocked ───────────────────────────────
        if (blockedIpRepository.isIpCurrentlyBlocked(clientIp, LocalDateTime.now())) {
            log.warn("🚫 IP {} is blocked", clientIp);
            saveLoginAttempt(null, clientIp, userAgent, null, null, 100.0, "IP_BLOCKED", "IP is blocked");
            return LoginResponse.builder()
                    .status(LoginResponse.Status.BLOCKED)
                    .message("Your IP address has been blocked due to suspicious activity.")
                    .riskScore(100.0)
                    .reasons(List.of("IP address temporarily blocked due to prior suspicious activity"))
                    .build();
        }

        // ── Step 4: Record attempt in Redis ──────────────────────────────
        rateLimitService.recordAttempt(clientIp);

        // ── Step 5: Fetch geolocation and device info ────────────────────
        GeoLocationData geoData = geoLocationService.getGeoLocation(clientIp);
        DeviceInfo deviceInfo = deviceFingerprintService.parseUserAgent(userAgent);

        // ── Step 6: Validate credentials ─────────────────────────────────
        Optional<User> userOpt = userRepository.findByEmail(loginRequest.getEmail());

        if (userOpt.isEmpty()) {
            log.warn("❌ User not found: {}", loginRequest.getEmail());
            velocityService.recordFailedAttempt(clientIp);
            saveLoginAttempt(null, clientIp, userAgent, geoData, deviceInfo, 0.0, "INVALID_CREDENTIALS", null);
            return LoginResponse.builder()
                    .status(LoginResponse.Status.INVALID_CREDENTIALS)
                    .message("Invalid email or password.")
                    .riskScore(0.0)
                    .build();
        }

        User user = userOpt.get();

        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPasswordHash())) {
            log.warn("❌ Invalid password for: {}", loginRequest.getEmail());
            velocityService.recordFailedAttempt(clientIp);
            saveLoginAttempt(user, clientIp, userAgent, geoData, deviceInfo, 0.0, "INVALID_CREDENTIALS", null);
            return LoginResponse.builder()
                    .status(LoginResponse.Status.INVALID_CREDENTIALS)
                    .message("Invalid email or password.")
                    .riskScore(0.0)
                    .build();
        }

        // ═══════════════════════════════════════════════════════════════
        //  Step 7: ▶ RUN RISK ENGINE ◀
        // ═══════════════════════════════════════════════════════════════
        RiskResult riskResult = riskEngineService.evaluate(user, geoData, deviceInfo, clientIp, timestamp);

        // ── Get last login info for dashboard ────────────────────────────
        String lastCity = null;
        String lastCountry = null;
        List<LoginAttempt> lastLogins = loginAttemptRepository.findByUser_IdOrderByTimestampDesc(user.getId());
        if (!lastLogins.isEmpty()) {
            LoginAttempt last = lastLogins.get(0);
            lastCity = last.getCity();
            lastCountry = last.getCountry();
        }

        // Determine display name
        String displayName = user.getName() != null ? user.getName() : user.getEmail().split("@")[0];

        // ── Step 8: Enforce action based on risk score ────────────────────
        LoginResponse response;

        switch (riskResult.getAction()) {
            case BLOCK -> {
                log.warn("🚫 LOGIN BLOCKED — Score: {} | Reasons: {}", riskResult.getScore(), riskResult.getReasons());

                // Block the IP for configured duration
                blockIp(clientIp, "Risk score " + riskResult.getScore() + ": " + riskResult.getReasons());

                // Send security alert email
                emailService.sendSecurityAlert(user.getEmail(), riskResult);

                // Calculate blocked-until timestamp
                LocalDateTime blockedUntil = LocalDateTime.now().plusMinutes(blockDurationMinutes);

                saveLoginAttempt(user, clientIp, userAgent, geoData, deviceInfo,
                        (double) riskResult.getScore(), "BLOCKED",
                        String.join("; ", riskResult.getReasons()));

                response = LoginResponse.builder()
                        .status(LoginResponse.Status.BLOCKED)
                        .message("Login blocked due to suspicious activity. A security alert has been sent to your email.")
                        .riskScore((double) riskResult.getScore())
                        .reasons(riskResult.getReasons())
                        .blockedUntil(blockedUntil.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                        .build();
            }
            case MFA -> {
                log.info("🔐 MFA REQUIRED — Score: {} | Reasons: {}", riskResult.getScore(), riskResult.getReasons());

                // Generate OTP and session token
                String otpCode = emailService.generateOtp();
                String sessionToken = otpService.generateSessionToken();

                // Store OTP in Redis with 5-minute TTL
                otpService.storeOtp(sessionToken, user.getEmail(), otpCode);

                // Send OTP email
                emailService.sendOtpEmail(user.getEmail(), otpCode);

                log.info("🔑 OTP Generated: {} | Session: {} (for {})", otpCode, sessionToken, user.getEmail());

                saveLoginAttempt(user, clientIp, userAgent, geoData, deviceInfo,
                        (double) riskResult.getScore(), "MFA_REQUIRED",
                        String.join("; ", riskResult.getReasons()));

                response = LoginResponse.builder()
                        .status(LoginResponse.Status.MFA_REQUIRED)
                        .message("Additional verification required. Check your email for a verification code.")
                        .riskScore((double) riskResult.getScore())
                        .sessionToken(sessionToken)
                        .userName(displayName)
                        .reasons(riskResult.getReasons())
                        .build();
            }
            default -> { // ALLOW
                log.info("✅ LOGIN ALLOWED — Score: {}", riskResult.getScore());

                // Register this device as known (so it won't trigger "new device" next time)
                registerKnownDevice(user, deviceInfo);

                // Reset velocity + rate limit counters
                velocityService.reset(clientIp);
                rateLimitService.resetLimit(clientIp);

                // Generate real JWT token
                String jwtToken = jwtUtil.generateToken(user.getEmail());

                saveLoginAttempt(user, clientIp, userAgent, geoData, deviceInfo,
                        (double) riskResult.getScore(), "ALLOWED",
                        riskResult.getReasons().isEmpty() ? null : String.join("; ", riskResult.getReasons()));

                response = LoginResponse.builder()
                        .status(LoginResponse.Status.SUCCESS)
                        .message("Login successful.")
                        .riskScore((double) riskResult.getScore())
                        .token(jwtToken)
                        .userName(displayName)
                        .lastLoginCity(lastCity)
                        .lastLoginCountry(lastCountry)
                        .build();
            }
        }

        return response;
    }

    /**
     * Persists a login attempt with full metadata to the database.
     */
    private void saveLoginAttempt(User user, String clientIp, String userAgent,
                                   GeoLocationData geoData, DeviceInfo deviceInfo,
                                   Double riskScore, String actionTaken, String riskReasons) {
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
                    .riskReasons(riskReasons)
                    .build();

            loginAttemptRepository.save(attempt);
            log.info("💾 Login attempt saved: IP={}, Action={}, Risk={}", clientIp, actionTaken, riskScore);
        } catch (Exception e) {
            log.error("Failed to save login attempt: {}", e.getMessage());
        }
    }

    /**
     * Block an IP address for the configured duration.
     */
    private void blockIp(String ipAddress, String reason) {
        try {
            if (!blockedIpRepository.existsByIpAddress(ipAddress)) {
                BlockedIp blocked = BlockedIp.builder()
                        .ipAddress(ipAddress)
                        .reason(reason)
                        .expiresAt(LocalDateTime.now().plusMinutes(blockDurationMinutes))
                        .build();
                blockedIpRepository.save(blocked);
                log.warn("🔒 IP {} blocked for {} minutes: {}", ipAddress, blockDurationMinutes, reason);
            }
        } catch (Exception e) {
            log.error("Failed to block IP {}: {}", ipAddress, e.getMessage());
        }
    }

    /**
     * Register a device as known for the user (prevents future "new device" flags).
     */
    private void registerKnownDevice(User user, DeviceInfo deviceInfo) {
        try {
            if (deviceInfo == null || deviceInfo.getFingerprint() == null) return;

            boolean exists = knownDeviceRepository.existsByUser_IdAndDeviceFingerprint(
                    user.getId(), deviceInfo.getFingerprint());

            if (!exists) {
                KnownDevice device = KnownDevice.builder()
                        .user(user)
                        .deviceFingerprint(deviceInfo.getFingerprint())
                        .build();
                knownDeviceRepository.save(device);
                log.info("📱 New device registered for user {}: {}", user.getEmail(), deviceInfo.getFingerprint());
            } else {
                // Update last_seen timestamp
                knownDeviceRepository.findByUser_IdAndDeviceFingerprint(user.getId(), deviceInfo.getFingerprint())
                        .ifPresent(d -> {
                            d.setLastSeen(LocalDateTime.now());
                            knownDeviceRepository.save(d);
                        });
            }
        } catch (Exception e) {
            log.error("Failed to register known device: {}", e.getMessage());
        }
    }
}
