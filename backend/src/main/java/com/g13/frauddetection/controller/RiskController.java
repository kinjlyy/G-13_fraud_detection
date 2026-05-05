package com.g13.frauddetection.controller;

import com.g13.frauddetection.dto.*;
import com.g13.frauddetection.model.User;
import com.g13.frauddetection.repository.UserRepository;
import com.g13.frauddetection.service.DeviceFingerprintService;
import com.g13.frauddetection.service.GeoLocationService;
import com.g13.frauddetection.service.RiskEngineService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * REST endpoint for testing the Risk Engine in isolation via Postman.
 * POST /api/risk/evaluate
 */
@Slf4j
@RestController
@RequestMapping("/api/risk")
@RequiredArgsConstructor
public class RiskController {

    private final RiskEngineService riskEngineService;
    private final GeoLocationService geoLocationService;
    private final DeviceFingerprintService deviceFingerprintService;
    private final UserRepository userRepository;

    /**
     * Evaluate risk for a given set of login metadata.
     * 
     * Postman Example:
     * POST http://localhost:8080/api/risk/evaluate
     * Content-Type: application/json
     * {
     *   "userId": 1,
     *   "ipAddress": "185.220.101.45",
     *   "userAgent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36",
     *   "email": "admin@g13.com"
     * }
     */
    @PostMapping("/evaluate")
    public ResponseEntity<RiskResult> evaluateRisk(
            @Valid @RequestBody RiskEvaluationRequest request) {

        log.info("📊 Risk evaluation requested for IP: {}", request.getIpAddress());

        // Resolve user
        User user = null;
        if (request.getUserId() != null) {
            user = userRepository.findById(request.getUserId()).orElse(null);
        } else if (request.getEmail() != null) {
            user = userRepository.findByEmail(request.getEmail()).orElse(null);
        }

        // Fetch geo + device data
        GeoLocationData geoData = geoLocationService.getGeoLocation(request.getIpAddress());
        DeviceInfo deviceInfo = deviceFingerprintService.parseUserAgent(request.getUserAgent());

        // Run the engine
        RiskResult result = riskEngineService.evaluate(
                user, geoData, deviceInfo,
                request.getIpAddress(),
                LocalDateTime.now()
        );

        return ResponseEntity.ok(result);
    }
}
