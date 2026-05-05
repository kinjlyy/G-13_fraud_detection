package com.g13.frauddetection.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis-backed rate limiting service.
 * Uses a sliding window counter per IP address to throttle login attempts.
 */
@Slf4j
@Service
public class RateLimitService {

    private final StringRedisTemplate redisTemplate;

    @Value("${rate.limit.max-attempts}")
    private int maxAttempts;

    @Value("${rate.limit.window-seconds}")
    private int windowSeconds;

    private static final String RATE_LIMIT_PREFIX = "rate_limit:login:";

    public RateLimitService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Checks if the given IP has exceeded the rate limit.
     * Returns true if the IP is rate-limited (should be blocked).
     */
    public boolean isRateLimited(String ipAddress) {
        try {
            String key = RATE_LIMIT_PREFIX + ipAddress;
            String countStr = redisTemplate.opsForValue().get(key);
            int count = countStr != null ? Integer.parseInt(countStr) : 0;

            boolean limited = count >= maxAttempts;
            if (limited) {
                log.warn("🚫 Rate limit exceeded for IP: {} ({} attempts in {}s window)",
                        ipAddress, count, windowSeconds);
            }
            return limited;
        } catch (Exception e) {
            log.error("Redis rate limit check failed for IP: {} — {}", ipAddress, e.getMessage());
            // Fail open — don't block legitimate users if Redis is down
            return false;
        }
    }

    /**
     * Records a login attempt for the given IP.
     * Increments the counter and sets TTL if it's a new key.
     */
    public void recordAttempt(String ipAddress) {
        try {
            String key = RATE_LIMIT_PREFIX + ipAddress;
            Long count = redisTemplate.opsForValue().increment(key);

            // Set expiry on first attempt
            if (count != null && count == 1) {
                redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
            }

            log.debug("📊 Rate limit counter for {}: {}/{}", ipAddress, count, maxAttempts);
        } catch (Exception e) {
            log.error("Redis rate limit record failed for IP: {} — {}", ipAddress, e.getMessage());
        }
    }

    /**
     * Returns the remaining attempts for an IP.
     */
    public int getRemainingAttempts(String ipAddress) {
        try {
            String key = RATE_LIMIT_PREFIX + ipAddress;
            String countStr = redisTemplate.opsForValue().get(key);
            int count = countStr != null ? Integer.parseInt(countStr) : 0;
            return Math.max(0, maxAttempts - count);
        } catch (Exception e) {
            return maxAttempts;
        }
    }

    /**
     * Resets the rate limit for an IP (e.g., after successful login).
     */
    public void resetLimit(String ipAddress) {
        try {
            String key = RATE_LIMIT_PREFIX + ipAddress;
            redisTemplate.delete(key);
            log.debug("✅ Rate limit reset for IP: {}", ipAddress);
        } catch (Exception e) {
            log.error("Redis rate limit reset failed for IP: {} — {}", ipAddress, e.getMessage());
        }
    }
}
