package com.g13.frauddetection.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;

/**
 * Custom security filter that intercepts every login request and extracts
 * metadata (IP, User-Agent, Timestamp) BEFORE authentication logic runs.
 * 
 * Metadata is stored as request attributes so downstream services can access it.
 */
@Slf4j
@Component
public class LoginMetadataFilter extends OncePerRequestFilter {

    public static final String ATTR_CLIENT_IP = "client_ip";
    public static final String ATTR_USER_AGENT = "client_user_agent";
    public static final String ATTR_TIMESTAMP = "request_timestamp";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // Only intercept login endpoint
        if (isLoginRequest(request)) {
            String clientIp = extractClientIp(request);
            String userAgent = request.getHeader("User-Agent");
            LocalDateTime timestamp = LocalDateTime.now();

            // Store as request attributes for downstream consumption
            request.setAttribute(ATTR_CLIENT_IP, clientIp);
            request.setAttribute(ATTR_USER_AGENT, userAgent != null ? userAgent : "Unknown");
            request.setAttribute(ATTR_TIMESTAMP, timestamp);

            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            log.info("🔍 LOGIN ATTEMPT INTERCEPTED");
            log.info("   IP Address : {}", clientIp);
            log.info("   User-Agent : {}", userAgent);
            log.info("   Timestamp  : {}", timestamp);
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Extracts the real client IP, handling proxy headers.
     */
    private String extractClientIp(HttpServletRequest request) {
        String[] headerNames = {
            "X-Forwarded-For",
            "X-Real-IP",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP",
            "HTTP_X_FORWARDED_FOR"
        };

        for (String header : headerNames) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For may contain multiple IPs; take the first (real client)
                return ip.split(",")[0].trim();
            }
        }

        return request.getRemoteAddr();
    }

    private boolean isLoginRequest(HttpServletRequest request) {
        return request.getRequestURI().contains("/api/auth/login")
               && "POST".equalsIgnoreCase(request.getMethod());
    }
}
