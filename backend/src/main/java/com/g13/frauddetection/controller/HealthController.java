package com.g13.frauddetection.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HealthController {

    private final DataSource dataSource;
    private final StringRedisTemplate redisTemplate;

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> status = new HashMap<>();
        status.put("service", "G-13 Fraud Detection System");
        status.put("status", "UP");
        status.put("timestamp", System.currentTimeMillis());

        // Check MySQL
        try (Connection conn = dataSource.getConnection()) {
            status.put("mysql", conn.isValid(2) ? "CONNECTED" : "ERROR");
        } catch (Exception e) {
            status.put("mysql", "ERROR: " + e.getMessage());
        }

        // Check Redis
        try {
            String pong = redisTemplate.getConnectionFactory().getConnection().ping();
            status.put("redis", pong != null ? "CONNECTED" : "ERROR");
        } catch (Exception e) {
            status.put("redis", "ERROR: " + e.getMessage());
        }

        return ResponseEntity.ok(status);
    }
}
