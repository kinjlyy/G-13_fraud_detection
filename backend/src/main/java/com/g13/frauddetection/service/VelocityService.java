package com.g13.frauddetection.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis-backed velocity check for brute force detection.
 * Tracks FAILED login attempts per IP within a tight window (60s default).
 * Separate from RateLimitService which tracks ALL attempts in a wider window.
 */
@Slf4j
@Service
public class VelocityService {

    private final StringRedisTemplate redisTemplate;

    @Value("${velocity.max-failed-attempts}")
    private int maxFailedAttempts;

    @Value("${velocity.window-seconds}")
    private int windowSeconds;

    private static final String VELOCITY_PREFIX = "velocity:failed:";

    public VelocityService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Record a failed login attempt for the given IP.
     * Returns the current count after increment.
     */
    public long recordFailedAttempt(String ipAddress) {
        try {
            String key = VELOCITY_PREFIX + ipAddress;
            Long count = redisTemplate.opsForValue().increment(key);

            if (count != null && count == 1) {
                redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
            }

            log.debug("⚡ Velocity counter for {}: {}/{} (window: {}s)",
                    ipAddress, count, maxFailedAttempts, windowSeconds);
            return count != null ? count : 0;
        } catch (Exception e) {
            log.error("Redis velocity record failed for IP: {} — {}", ipAddress, e.getMessage());
            return 0;
        }
    }

    /**
     * Check if the IP has exceeded the failed attempt threshold.
     * Returns true if brute force is detected (5+ failures in 60s).
     */
    public boolean isBruteForce(String ipAddress) {
        try {
            String key = VELOCITY_PREFIX + ipAddress;
            String countStr = redisTemplate.opsForValue().get(key);
            int count = countStr != null ? Integer.parseInt(countStr) : 0;

            boolean detected = count >= maxFailedAttempts;
            if (detected) {
                log.warn("🚨 BRUTE FORCE DETECTED: IP {} has {} failed attempts in {}s",
                        ipAddress, count, windowSeconds);
            }
            return detected;
        } catch (Exception e) {
            log.error("Redis velocity check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Get the current failed attempt count for an IP.
     */
    public int getFailedCount(String ipAddress) {
        try {
            String key = VELOCITY_PREFIX + ipAddress;
            String countStr = redisTemplate.opsForValue().get(key);
            return countStr != null ? Integer.parseInt(countStr) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Reset the velocity counter (e.g., after successful login).
     */
    public void reset(String ipAddress) {
        try {
            redisTemplate.delete(VELOCITY_PREFIX + ipAddress);
            log.debug("✅ Velocity counter reset for IP: {}", ipAddress);
        } catch (Exception e) {
            log.error("Redis velocity reset failed: {}", e.getMessage());
        }
    }
}
