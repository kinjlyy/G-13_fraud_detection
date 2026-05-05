package com.g13.frauddetection.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

/**
 * OTP lifecycle management using Redis.
 *
 * Redis keys:
 *   otp:{sessionToken}          → "email:otpCode"   (TTL 5 min)
 *   otp:attempts:{sessionToken} → attempt count      (TTL 5 min)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OtpService {

    private final StringRedisTemplate redisTemplate;

    private static final Duration OTP_TTL = Duration.ofMinutes(5);
    private static final int MAX_ATTEMPTS = 3;
    private static final String OTP_KEY_PREFIX = "otp:";
    private static final String ATTEMPT_KEY_PREFIX = "otp:attempts:";

    /**
     * Generate a unique session token (UUID).
     */
    public String generateSessionToken() {
        return UUID.randomUUID().toString();
    }

    /**
     * Store OTP in Redis with 5-minute TTL.
     * Value format: "email:otpCode"
     */
    public void storeOtp(String sessionToken, String email, String otpCode) {
        String key = OTP_KEY_PREFIX + sessionToken;
        String value = email + ":" + otpCode;
        redisTemplate.opsForValue().set(key, value, OTP_TTL);
        log.info("🔐 OTP stored in Redis — session: {}, email: {}, TTL: 5 min", sessionToken, email);
    }

    /**
     * Verify OTP from Redis.
     *
     * @return the email if valid, null if invalid or expired
     */
    public String verifyOtp(String sessionToken, String otpCode) {
        String key = OTP_KEY_PREFIX + sessionToken;
        String value = redisTemplate.opsForValue().get(key);

        if (value == null) {
            log.warn("❌ OTP not found or expired for session: {}", sessionToken);
            return null;
        }

        String[] parts = value.split(":", 2);
        if (parts.length != 2) {
            log.error("❌ Corrupted OTP value in Redis for session: {}", sessionToken);
            return null;
        }

        String storedEmail = parts[0];
        String storedOtp = parts[1];

        if (storedOtp.equals(otpCode)) {
            // OTP valid — delete it (one-time use)
            redisTemplate.delete(key);
            redisTemplate.delete(ATTEMPT_KEY_PREFIX + sessionToken);
            log.info("✅ OTP verified successfully for: {}", storedEmail);
            return storedEmail;
        }

        log.warn("❌ Invalid OTP attempt for session: {}", sessionToken);
        return null;
    }

    /**
     * Increment failed OTP attempt count.
     *
     * @return current attempt count after increment
     */
    public int incrementAttempt(String sessionToken) {
        String key = ATTEMPT_KEY_PREFIX + sessionToken;
        Long count = redisTemplate.opsForValue().increment(key);

        // Set TTL on first attempt
        if (count != null && count == 1) {
            redisTemplate.expire(key, OTP_TTL);
        }

        int attempts = count != null ? count.intValue() : 1;
        log.warn("⚠️ OTP attempt #{} for session: {}", attempts, sessionToken);

        // If max attempts exceeded, delete OTP so it can't be tried again
        if (attempts >= MAX_ATTEMPTS) {
            redisTemplate.delete(OTP_KEY_PREFIX + sessionToken);
            log.warn("🚫 OTP blocked — max {} attempts exceeded for session: {}", MAX_ATTEMPTS, sessionToken);
        }

        return attempts;
    }

    /**
     * Check if attempts are exhausted.
     */
    public boolean isBlocked(String sessionToken) {
        String key = ATTEMPT_KEY_PREFIX + sessionToken;
        String val = redisTemplate.opsForValue().get(key);
        if (val == null) return false;
        return Integer.parseInt(val) >= MAX_ATTEMPTS;
    }

    /**
     * Get remaining attempts.
     */
    public int getRemainingAttempts(String sessionToken) {
        String key = ATTEMPT_KEY_PREFIX + sessionToken;
        String val = redisTemplate.opsForValue().get(key);
        if (val == null) return MAX_ATTEMPTS;
        return Math.max(0, MAX_ATTEMPTS - Integer.parseInt(val));
    }
}
