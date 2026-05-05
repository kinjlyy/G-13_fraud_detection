package com.g13.frauddetection.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Lightweight JWT utility using pure-Java HMAC-SHA256.
 * Generates standard JWT tokens: base64(header).base64(payload).base64(signature)
 */
@Slf4j
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    private static final String HEADER = base64Encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");

    /**
     * Generate a JWT token for the given email.
     */
    public String generateToken(String email) {
        long now = System.currentTimeMillis();
        long exp = now + expirationMs;

        String payload = String.format(
                "{\"sub\":\"%s\",\"iat\":%d,\"exp\":%d}",
                email, now / 1000, exp / 1000
        );

        String encodedPayload = base64Encode(payload);
        String content = HEADER + "." + encodedPayload;
        String signature = hmacSha256(content);

        String token = content + "." + signature;
        log.debug("🔑 JWT generated for: {}", email);
        return token;
    }

    /**
     * Validate a JWT token and extract the email (subject).
     * Returns null if the token is invalid or expired.
     */
    public String validateTokenAndGetEmail(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return null;

            // Verify signature
            String content = parts[0] + "." + parts[1];
            String expectedSignature = hmacSha256(content);
            if (!expectedSignature.equals(parts[2])) {
                log.warn("❌ JWT signature mismatch");
                return null;
            }

            // Decode payload
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);

            // Extract expiration
            long exp = extractLongField(payload, "exp");
            if (System.currentTimeMillis() / 1000 > exp) {
                log.warn("❌ JWT token expired");
                return null;
            }

            // Extract subject (email)
            return extractStringField(payload, "sub");

        } catch (Exception e) {
            log.error("❌ JWT validation failed: {}", e.getMessage());
            return null;
        }
    }

    private String hmacSha256(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute HMAC-SHA256", e);
        }
    }

    private static String base64Encode(String input) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(input.getBytes(StandardCharsets.UTF_8));
    }

    private String extractStringField(String json, String field) {
        String search = "\"" + field + "\":\"";
        int start = json.indexOf(search);
        if (start == -1) return null;
        start += search.length();
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }

    private long extractLongField(String json, String field) {
        String search = "\"" + field + "\":";
        int start = json.indexOf(search);
        if (start == -1) return 0;
        start += search.length();
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
            end++;
        }
        return Long.parseLong(json.substring(start, end));
    }
}
