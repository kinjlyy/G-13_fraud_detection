package com.g13.frauddetection.controller;

import com.g13.frauddetection.dto.*;
import com.g13.frauddetection.model.AdminConfig;
import com.g13.frauddetection.model.LoginAttempt;
import com.g13.frauddetection.repository.AdminConfigRepository;
import com.g13.frauddetection.repository.BlockedIpRepository;
import com.g13.frauddetection.repository.LoginAttemptRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Admin Dashboard API endpoints.
 * Provides stats, login attempt records, map data, and rule configuration management.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Slf4j
public class AdminController {

    private final LoginAttemptRepository loginAttemptRepository;
    private final BlockedIpRepository blockedIpRepository;
    private final AdminConfigRepository adminConfigRepository;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ────────────────────────────────────────────────────────────────
    // GET /api/admin/stats — 4 stat card numbers
    // ────────────────────────────────────────────────────────────────
    @GetMapping("/stats")
    public ResponseEntity<AdminStatsResponse> getStats() {
        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        LocalDateTime fiveMinutesAgo = LocalDateTime.now().minusMinutes(5);

        long totalLoginsToday = loginAttemptRepository.countLoginsSince(startOfToday);
        long suspiciousAttempts = loginAttemptRepository.countSuspiciousSince(30.0, startOfToday);
        long blockedIps = blockedIpRepository.count();
        long activeThreats = loginAttemptRepository.countActiveThreats(50.0, fiveMinutesAgo);

        AdminStatsResponse stats = AdminStatsResponse.builder()
                .totalLoginsToday(totalLoginsToday)
                .suspiciousAttempts(suspiciousAttempts)
                .blockedIps(blockedIps)
                .activeThreats(activeThreats)
                .build();

        log.debug("📊 Admin Stats — Logins: {}, Suspicious: {}, Blocked IPs: {}, Active Threats: {}",
                totalLoginsToday, suspiciousAttempts, blockedIps, activeThreats);

        return ResponseEntity.ok(stats);
    }

    // ────────────────────────────────────────────────────────────────
    // GET /api/admin/attempts?limit=100 — incident log records
    // ────────────────────────────────────────────────────────────────
    @GetMapping("/attempts")
    public ResponseEntity<List<AttemptRecord>> getAttempts(@RequestParam(defaultValue = "100") int limit) {
        List<LoginAttempt> attempts = loginAttemptRepository.findTop100ByOrderByTimestampDesc();

        List<AttemptRecord> records = attempts.stream()
                .limit(limit)
                .map(la -> AttemptRecord.builder()
                        .id(la.getId())
                        .timestamp(la.getTimestamp() != null ? la.getTimestamp().format(FORMATTER) : "")
                        .userEmail(la.getUser() != null ? la.getUser().getEmail() : "Unknown")
                        .ipAddress(la.getIpAddress())
                        .country(la.getCountry() != null ? la.getCountry() : "Unknown")
                        .city(la.getCity() != null ? la.getCity() : "Unknown")
                        .deviceType(la.getDeviceType() != null ? la.getDeviceType() : "Unknown")
                        .browser(la.getBrowser() != null ? la.getBrowser() : "Unknown")
                        .riskScore(la.getRiskScore() != null ? la.getRiskScore() : 0.0)
                        .actionTaken(la.getActionTaken() != null ? la.getActionTaken() : "ALLOWED")
                        .riskReasons(la.getRiskReasons() != null ? la.getRiskReasons() : "")
                        .latitude(la.getLatitude())
                        .longitude(la.getLongitude())
                        .build())
                .collect(Collectors.toList());

        return ResponseEntity.ok(records);
    }

    // ────────────────────────────────────────────────────────────────
    // GET /api/admin/map-data — lat/long + action for today's attempts
    // ────────────────────────────────────────────────────────────────
    @GetMapping("/map-data")
    public ResponseEntity<List<MapDataPoint>> getMapData() {
        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        List<LoginAttempt> attempts = loginAttemptRepository.findTodayWithCoordinates(startOfToday);

        List<MapDataPoint> points = attempts.stream()
                .map(la -> MapDataPoint.builder()
                        .id(la.getId())
                        .latitude(la.getLatitude())
                        .longitude(la.getLongitude())
                        .actionTaken(la.getActionTaken() != null ? la.getActionTaken() : "ALLOWED")
                        .ipAddress(la.getIpAddress())
                        .country(la.getCountry() != null ? la.getCountry() : "Unknown")
                        .city(la.getCity() != null ? la.getCity() : "")
                        .riskScore(la.getRiskScore() != null ? la.getRiskScore() : 0.0)
                        .riskReasons(la.getRiskReasons() != null ? la.getRiskReasons() : "")
                        .timestamp(la.getTimestamp() != null ? la.getTimestamp().format(FORMATTER) : "")
                        .build())
                .collect(Collectors.toList());

        return ResponseEntity.ok(points);
    }

    // ────────────────────────────────────────────────────────────────
    // POST /api/admin/config — save rule configuration
    // ────────────────────────────────────────────────────────────────
    @PostMapping("/config")
    public ResponseEntity<Map<String, Object>> saveConfig(@RequestBody AdminConfigRequest request) {
        // Always update the single config row (id=1), or create it
        AdminConfig config = adminConfigRepository.findById(1L)
                .orElse(AdminConfig.builder().build());

        config.setMaxFailedAttempts(request.getMaxFailedAttempts());
        config.setVelocityWindowSeconds(request.getVelocityWindowSeconds());
        config.setFlaggedCountries(request.getFlaggedCountries());
        config.setImpossibleTravelEnabled(request.isImpossibleTravelEnabled());

        adminConfigRepository.save(config);

        log.info("⚙️ Admin config updated — Max attempts: {}, Velocity window: {}s, Flagged countries: {}, Impossible travel: {}",
                request.getMaxFailedAttempts(),
                request.getVelocityWindowSeconds(),
                request.getFlaggedCountries(),
                request.isImpossibleTravelEnabled());

        return ResponseEntity.ok(Map.of(
                "status", "saved",
                "message", "Configuration saved successfully"
        ));
    }

    // ────────────────────────────────────────────────────────────────
    // GET /api/admin/config — retrieve current configuration
    // ────────────────────────────────────────────────────────────────
    @GetMapping("/config")
    public ResponseEntity<AdminConfig> getConfig() {
        AdminConfig config = adminConfigRepository.findById(1L)
                .orElse(AdminConfig.builder()
                        .maxFailedAttempts(5)
                        .velocityWindowSeconds(60)
                        .flaggedCountries("")
                        .impossibleTravelEnabled(true)
                        .build());
        return ResponseEntity.ok(config);
    }

    // ── Legacy endpoints (preserved for backward compatibility) ──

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
