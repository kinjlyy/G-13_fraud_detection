package com.g13.frauddetection.service;

import com.g13.frauddetection.dto.DeviceInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ua_parser.Client;
import ua_parser.Parser;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Parses User-Agent strings using UAParser to extract device type,
 * browser, OS info, and generates a device fingerprint hash.
 */
@Slf4j
@Service
public class DeviceFingerprintService {

    private final Parser uaParser;

    public DeviceFingerprintService() {
        this.uaParser = new Parser();
    }

    /**
     * Given a raw User-Agent string, returns structured device info.
     */
    public DeviceInfo parseUserAgent(String userAgent) {
        try {
            if (userAgent == null || userAgent.isEmpty()) {
                return DeviceInfo.builder()
                        .deviceType("Unknown")
                        .browser("Unknown")
                        .os("Unknown")
                        .fingerprint("unknown")
                        .build();
            }

            Client client = uaParser.parse(userAgent);

            String browser = formatBrowser(client);
            String os = formatOs(client);
            String deviceType = determineDeviceType(client, userAgent);
            String fingerprint = generateFingerprint(browser, os, deviceType);

            log.info("📱 Device Parsed:");
            log.info("   Browser    : {}", browser);
            log.info("   OS         : {}", os);
            log.info("   Device Type: {}", deviceType);
            log.info("   Fingerprint: {}", fingerprint);

            return DeviceInfo.builder()
                    .browser(browser)
                    .os(os)
                    .deviceType(deviceType)
                    .fingerprint(fingerprint)
                    .build();

        } catch (Exception e) {
            log.error("Failed to parse User-Agent: {} — {}", userAgent, e.getMessage());
            return DeviceInfo.builder()
                    .deviceType("Unknown")
                    .browser("Unknown")
                    .os("Unknown")
                    .fingerprint("parse-error")
                    .build();
        }
    }

    private String formatBrowser(Client client) {
        if (client.userAgent == null || client.userAgent.family == null) {
            return "Unknown";
        }
        String version = client.userAgent.major != null ? " " + client.userAgent.major : "";
        return client.userAgent.family + version;
    }

    private String formatOs(Client client) {
        if (client.os == null || client.os.family == null) {
            return "Unknown";
        }
        String version = client.os.major != null ? " " + client.os.major : "";
        return client.os.family + version;
    }

    /**
     * Determines device type based on UA parser output and raw UA string heuristics.
     */
    private String determineDeviceType(Client client, String userAgent) {
        String ua = userAgent.toLowerCase();

        if (client.device != null && client.device.family != null
                && !client.device.family.equals("Other")) {
            return client.device.family;
        }

        if (ua.contains("mobile") || ua.contains("android") || ua.contains("iphone")) {
            return "Mobile";
        } else if (ua.contains("tablet") || ua.contains("ipad")) {
            return "Tablet";
        } else if (ua.contains("bot") || ua.contains("crawler") || ua.contains("spider")) {
            return "Bot";
        }

        return "Computer";
    }

    /**
     * Generates a SHA-256 based fingerprint from device attributes.
     */
    private String generateFingerprint(String browser, String os, String deviceType) {
        try {
            String raw = browser + "|" + os + "|" + deviceType;
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));

            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString().substring(0, 16); // Short fingerprint
        } catch (Exception e) {
            return "fp-error";
        }
    }
}
