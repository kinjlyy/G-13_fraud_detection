package com.g13.frauddetection.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.g13.frauddetection.dto.GeoLocationData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * Integrates with ipinfo.io API to resolve IP addresses into
 * geolocation data: country, city, lat/lng, ISP, etc.
 */
@Slf4j
@Service
public class GeoLocationService {

    @Value("${ipinfo.api.token}")
    private String apiToken;

    @Value("${ipinfo.api.url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Given an IP address, calls ipinfo.io and returns structured geo data.
     * Falls back to empty GeoLocationData on any error.
     */
    public GeoLocationData getGeoLocation(String ipAddress) {
        try {
            // Skip localhost / private IPs — ipinfo.io won't resolve them
            if (isPrivateIp(ipAddress)) {
                log.debug("Private/localhost IP detected ({}), returning default geo data", ipAddress);
                return GeoLocationData.builder()
                        .ip(ipAddress)
                        .country("Local")
                        .city("Localhost")
                        .latitude(0.0)
                        .longitude(0.0)
                        .build();
            }

            String url = String.format("%s/%s?token=%s", apiUrl, ipAddress, apiToken);
            log.info("🌍 Fetching geolocation for IP: {}", ipAddress);

            String responseBody = restTemplate.getForObject(url, String.class);
            JsonNode json = objectMapper.readTree(responseBody);

            GeoLocationData geoData = GeoLocationData.fromIpInfoResponse(
                    getJsonField(json, "ip"),
                    getJsonField(json, "country"),
                    getJsonField(json, "city"),
                    getJsonField(json, "region"),
                    getJsonField(json, "loc"),
                    getJsonField(json, "timezone"),
                    getJsonField(json, "org")
            );

            log.info("📍 Geo Result: {} → {}, {} ({}, {})",
                    ipAddress, geoData.getCity(), geoData.getCountry(),
                    geoData.getLatitude(), geoData.getLongitude());

            return geoData;

        } catch (Exception e) {
            log.error("Failed to fetch geolocation for IP: {} — {}", ipAddress, e.getMessage());
            return GeoLocationData.builder()
                    .ip(ipAddress)
                    .country("Unknown")
                    .city("Unknown")
                    .build();
        }
    }

    private String getJsonField(JsonNode json, String field) {
        return json.has(field) && !json.get(field).isNull()
                ? json.get(field).asText()
                : null;
    }

    private boolean isPrivateIp(String ip) {
        return ip.equals("127.0.0.1")
                || ip.equals("0:0:0:0:0:0:0:1")
                || ip.equals("::1")
                || ip.startsWith("10.")
                || ip.startsWith("172.16.")
                || ip.startsWith("192.168.");
    }
}
