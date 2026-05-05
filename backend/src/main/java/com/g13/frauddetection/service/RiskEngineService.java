package com.g13.frauddetection.service;

import com.g13.frauddetection.dto.DeviceInfo;
import com.g13.frauddetection.dto.GeoLocationData;
import com.g13.frauddetection.dto.RiskResult;
import com.g13.frauddetection.model.LoginAttempt;
import com.g13.frauddetection.model.User;
import com.g13.frauddetection.repository.KnownDeviceRepository;
import com.g13.frauddetection.repository.LoginAttemptRepository;
import com.g13.frauddetection.util.HaversineUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ═══════════════════════════════════════════════════════════════
 *  G-13 RISK SCORING ENGINE
 *  The core intelligence layer of the Fraud Detection System.
 * ═══════════════════════════════════════════════════════════════
 *
 *  Receives login metadata → returns a score 0–100 with:
 *    - Action: ALLOW / MFA / BLOCK
 *    - Reasons: human-readable list of triggered rules
 *    - Metadata: the evaluated context
 *
 *  SCORING RULES (additive):
 *    +20  New Device (fingerprint not in known_devices)
 *    +25  New Country/Location (differs from user's history)
 *    +35  Impossible Travel (Haversine >500km in <3 hours)
 *    +30  Brute Force / Velocity (5+ failed attempts in 60s)
 *    +40  Blacklisted IP Range (TOR/VPN CIDR match)
 *    +10  Odd Hours Login (outside 9AM–9PM user-local time)
 *
 *  THRESHOLDS:
 *    0–30  → ALLOW
 *    31–70 → MFA (trigger OTP)
 *    71–100 → BLOCK (lock 30 mins + alert email)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RiskEngineService {

    private final LoginAttemptRepository loginAttemptRepository;
    private final KnownDeviceRepository knownDeviceRepository;
    private final VelocityService velocityService;
    private final BlacklistService blacklistService;

    @Value("${risk.threshold.mfa}")
    private int mfaThreshold;

    @Value("${risk.threshold.block}")
    private int blockThreshold;

    // ── Scoring weights ──────────────────────────────────────────
    private static final int SCORE_NEW_DEVICE = 20;
    private static final int SCORE_NEW_COUNTRY = 25;
    private static final int SCORE_IMPOSSIBLE_TRAVEL = 35;
    private static final int SCORE_BRUTE_FORCE = 30;
    private static final int SCORE_BLACKLISTED_IP = 40;
    private static final int SCORE_ODD_HOURS = 10;

    /**
     * Evaluate risk for a login attempt.
     *
     * @param user       The authenticated user (may be null if creds invalid)
     * @param geoData    Geolocation data from ipinfo.io
     * @param deviceInfo Parsed User-Agent data
     * @param ipAddress  Client IP address
     * @param timestamp  Time of the login attempt
     * @return RiskResult with score, action, reasons, and metadata
     */
    public RiskResult evaluate(User user, GeoLocationData geoData,
                                DeviceInfo deviceInfo, String ipAddress,
                                LocalDateTime timestamp) {

        RiskResult result = RiskResult.builder()
                .score(0)
                .reasons(new java.util.ArrayList<>())
                .metadata(new HashMap<>())
                .build();

        log.info("═══════════════════════════════════════════════════════");
        log.info("🧠 RISK ENGINE — Evaluating login attempt");
        log.info("   User: {}", user != null ? user.getEmail() : "UNKNOWN");
        log.info("   IP: {} | Country: {} | City: {}",
                ipAddress,
                geoData != null ? geoData.getCountry() : "N/A",
                geoData != null ? geoData.getCity() : "N/A");
        log.info("   Device: {} | Browser: {}",
                deviceInfo != null ? deviceInfo.getDeviceType() : "N/A",
                deviceInfo != null ? deviceInfo.getBrowser() : "N/A");
        log.info("═══════════════════════════════════════════════════════");

        // ── Rule 1: Blacklisted IP Range (+40) ───────────────────────
        checkBlacklistedIp(result, ipAddress);

        // ── Rule 2: Brute Force / Velocity (+30) ─────────────────────
        checkBruteForce(result, ipAddress);

        // Rules 3-6 require a known user
        if (user != null) {
            // ── Rule 3: New Device (+20) ─────────────────────────────
            checkNewDevice(result, user, deviceInfo);

            // ── Rule 4: New Country / Location (+25) ─────────────────
            checkNewCountry(result, user, geoData);

            // ── Rule 5: Impossible Travel (+35) ──────────────────────
            checkImpossibleTravel(result, user, geoData, timestamp);

            // ── Rule 6: Odd Hours Login (+10) ────────────────────────
            checkOddHours(result, user, timestamp);
        }

        // ── Resolve final action ─────────────────────────────────────
        result.resolveAction(mfaThreshold, blockThreshold);

        // ── Populate metadata ────────────────────────────────────────
        Map<String, Object> meta = new HashMap<>();
        meta.put("ip", ipAddress);
        meta.put("country", geoData != null ? geoData.getCountry() : null);
        meta.put("city", geoData != null ? geoData.getCity() : null);
        meta.put("device", deviceInfo != null ? deviceInfo.getDeviceType() : null);
        meta.put("browser", deviceInfo != null ? deviceInfo.getBrowser() : null);
        meta.put("timestamp", timestamp.toString());
        meta.put("userId", user != null ? user.getId() : null);
        result.setMetadata(meta);

        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        log.info("🎯 RISK RESULT");
        log.info("   Score  : {}/100", result.getScore());
        log.info("   Action : {}", result.getAction());
        log.info("   Reasons: {}", result.getReasons());
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");

        return result;
    }

    // ═══════════════════════════════════════════════════════════════
    //  RULE IMPLEMENTATIONS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Rule 1: Blacklisted IP Range (+40)
     * Check if IP falls within known VPN/TOR/proxy CIDR ranges.
     */
    private void checkBlacklistedIp(RiskResult result, String ipAddress) {
        if (blacklistService.isBlacklisted(ipAddress)) {
            String reason = blacklistService.getBlacklistReason(ipAddress);
            result.addRisk(SCORE_BLACKLISTED_IP,
                    "Blacklisted IP Range: " + reason);
            log.warn("   🔴 +{} Blacklisted IP: {}", SCORE_BLACKLISTED_IP, reason);
        }
    }

    /**
     * Rule 2: Brute Force / Velocity (+30)
     * 5+ failed attempts from same IP in 60 seconds.
     */
    private void checkBruteForce(RiskResult result, String ipAddress) {
        if (velocityService.isBruteForce(ipAddress)) {
            int count = velocityService.getFailedCount(ipAddress);
            result.addRisk(SCORE_BRUTE_FORCE,
                    String.format("Brute Force: %d failed attempts in 60s window", count));
            log.warn("   🔴 +{} Brute Force: {} failed attempts", SCORE_BRUTE_FORCE, count);
        }
    }

    /**
     * Rule 3: New Device (+20)
     * User-Agent fingerprint not found in known_devices table for this user.
     */
    private void checkNewDevice(RiskResult result, User user, DeviceInfo deviceInfo) {
        if (deviceInfo == null || deviceInfo.getFingerprint() == null) return;

        boolean known = knownDeviceRepository.existsByUser_IdAndDeviceFingerprint(
                user.getId(), deviceInfo.getFingerprint());

        if (!known) {
            result.addRisk(SCORE_NEW_DEVICE,
                    String.format("New Device Detected: %s / %s",
                            deviceInfo.getDeviceType(), deviceInfo.getBrowser()));
            log.warn("   🟡 +{} New Device: {} / {}",
                    SCORE_NEW_DEVICE, deviceInfo.getDeviceType(), deviceInfo.getBrowser());
        }
    }

    /**
     * Rule 4: New Country / Location (+25)
     * IP geolocation country differs from ALL of user's past logins.
     */
    private void checkNewCountry(RiskResult result, User user, GeoLocationData geoData) {
        if (geoData == null || geoData.getCountry() == null) return;

        // Look at user's login history from the past 90 days
        LocalDateTime since = LocalDateTime.now().minusDays(90);
        List<LoginAttempt> history = loginAttemptRepository.findRecentByUserId(user.getId(), since);

        if (history.isEmpty()) {
            // First login — don't flag, but note it
            log.info("   ℹ️  First login for user — no country history to compare");
            return;
        }

        boolean countrySeenBefore = history.stream()
                .anyMatch(attempt -> geoData.getCountry().equals(attempt.getCountry()));

        if (!countrySeenBefore) {
            result.addRisk(SCORE_NEW_COUNTRY,
                    String.format("New Country: %s (never seen in %d past logins)",
                            geoData.getCountry(), history.size()));
            log.warn("   🟠 +{} New Country: {}", SCORE_NEW_COUNTRY, geoData.getCountry());
        }
    }

    /**
     * Rule 5: Impossible Travel (+35)
     * User logged in from Country A less than 3 hours ago, now from Country B.
     * Uses Haversine formula: distance > 500km AND time < 3 hours → flag.
     */
    private void checkImpossibleTravel(RiskResult result, User user,
                                        GeoLocationData geoData, LocalDateTime timestamp) {
        if (geoData == null || geoData.getLatitude() == null || geoData.getLongitude() == null) return;

        // Get the most recent login attempt with geo data
        LocalDateTime threeHoursAgo = timestamp.minusHours(3);
        List<LoginAttempt> recentLogins = loginAttemptRepository.findRecentByUserId(
                user.getId(), threeHoursAgo);

        for (LoginAttempt lastLogin : recentLogins) {
            if (lastLogin.getLatitude() == null || lastLogin.getLongitude() == null) continue;
            if (lastLogin.getTimestamp() == null) continue;

            double hoursApart = Duration.between(lastLogin.getTimestamp(), timestamp).toMinutes() / 60.0;

            if (hoursApart <= 0) continue; // same timestamp, skip

            boolean impossible = HaversineUtil.isImpossibleTravel(
                    lastLogin.getLatitude(), lastLogin.getLongitude(),
                    geoData.getLatitude(), geoData.getLongitude(),
                    hoursApart);

            if (impossible) {
                String distance = HaversineUtil.formatDistance(
                        lastLogin.getLatitude(), lastLogin.getLongitude(),
                        geoData.getLatitude(), geoData.getLongitude());

                result.addRisk(SCORE_IMPOSSIBLE_TRAVEL,
                        String.format("Impossible Travel: %s in %.1f hours (from %s to %s)",
                                distance, hoursApart,
                                lastLogin.getCity() != null ? lastLogin.getCity() : lastLogin.getCountry(),
                                geoData.getCity() != null ? geoData.getCity() : geoData.getCountry()));

                log.warn("   🔴 +{} Impossible Travel: {} in {:.1f}h",
                        SCORE_IMPOSSIBLE_TRAVEL, distance, hoursApart);
                break; // One impossible travel flag is enough
            }
        }
    }

    /**
     * Rule 6: Odd Hours Login (+10)
     * If the login is outside the user's typical active window (9AM–9PM).
     * Uses the current server time as proxy (could use timezone from ipinfo).
     */
    private void checkOddHours(RiskResult result, User user, LocalDateTime timestamp) {
        int hour = timestamp.getHour();

        // Check user's historical login pattern
        LocalDateTime since = LocalDateTime.now().minusDays(30);
        List<LoginAttempt> history = loginAttemptRepository.findRecentByUserId(user.getId(), since);

        if (history.size() >= 5) {
            // Calculate average login hour from history
            double avgHour = history.stream()
                    .filter(a -> a.getTimestamp() != null)
                    .mapToInt(a -> a.getTimestamp().getHour())
                    .average()
                    .orElse(12.0);

            // If current login is more than 6 hours away from average, flag it
            double diff = Math.abs(hour - avgHour);
            if (diff > 12) diff = 24 - diff; // handle wrap-around

            if (diff > 6) {
                result.addRisk(SCORE_ODD_HOURS,
                        String.format("Odd Hours Login: %02d:00 (avg pattern: %02d:00)",
                                hour, (int) avgHour));
                log.warn("   🟡 +{} Odd Hours: {}:00 vs avg {}:00",
                        SCORE_ODD_HOURS, hour, (int) avgHour);
                return;
            }
        }

        // Fallback: simple 9AM-9PM check if not enough history
        if (hour < 6 || hour > 23) {
            result.addRisk(SCORE_ODD_HOURS,
                    String.format("Odd Hours Login: %02d:00 (outside normal window)", hour));
            log.warn("   🟡 +{} Odd Hours: {}:00", SCORE_ODD_HOURS, hour);
        }
    }
}
