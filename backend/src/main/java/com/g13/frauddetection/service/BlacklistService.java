package com.g13.frauddetection.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.util.List;

/**
 * Checks incoming IPs against a hardcoded list of known VPN, TOR, and
 * proxy CIDR ranges. In production you'd use a database or API for this,
 * but for a hackathon demo these well-known ranges are sufficient.
 */
@Slf4j
@Service
public class BlacklistService {

    /**
     * Known TOR exit node and VPN/proxy CIDR ranges.
     * Format: "startIp-endIp" or "CIDR" notation.
     * These are real-world ranges commonly associated with anonymization.
     */
    private static final List<CidrRange> BLACKLISTED_RANGES = List.of(
            // TOR exit node ranges (common)
            new CidrRange("185.220.100.0", 24),
            new CidrRange("185.220.101.0", 24),
            new CidrRange("185.220.102.0", 24),
            new CidrRange("199.249.230.0", 24),
            new CidrRange("204.85.191.0", 24),
            new CidrRange("104.244.72.0", 22),
            new CidrRange("109.70.100.0", 24),
            new CidrRange("171.25.193.0", 24),

            // Known VPN/Proxy ranges
            new CidrRange("198.54.128.0", 17),    // NordVPN range
            new CidrRange("103.86.96.0", 22),     // NordVPN
            new CidrRange("146.70.0.0", 16),      // Mullvad VPN
            new CidrRange("45.83.220.0", 22),      // Surfshark
            new CidrRange("37.120.0.0", 16),       // M247 (VPN hosting)
            new CidrRange("193.138.218.0", 24),    // Mullvad

            // Cloud provider ranges often used for bots
            new CidrRange("35.0.0.0", 8),          // Google Cloud subset
            new CidrRange("52.0.0.0", 8),          // AWS subset
            new CidrRange("13.0.0.0", 8)           // Azure subset
    );

    /**
     * Check if the given IP falls within any blacklisted CIDR range.
     */
    public boolean isBlacklisted(String ipAddress) {
        try {
            if (isPrivateIp(ipAddress)) {
                return false; // Don't flag localhost/private IPs
            }

            long ipLong = ipToLong(ipAddress);

            for (CidrRange range : BLACKLISTED_RANGES) {
                if (range.contains(ipLong)) {
                    log.warn("🚫 IP {} matched blacklisted range: {}/{}",
                            ipAddress, range.baseIp, range.prefixLength);
                    return true;
                }
            }

            return false;
        } catch (Exception e) {
            log.error("Blacklist check failed for IP: {} — {}", ipAddress, e.getMessage());
            return false;
        }
    }

    /**
     * Get the matched blacklist range description (for risk reasons).
     */
    public String getBlacklistReason(String ipAddress) {
        try {
            long ipLong = ipToLong(ipAddress);
            for (CidrRange range : BLACKLISTED_RANGES) {
                if (range.contains(ipLong)) {
                    return String.format("IP matches known VPN/TOR range %s/%d",
                            range.baseIp, range.prefixLength);
                }
            }
        } catch (Exception e) {
            // ignore
        }
        return "IP matches blacklisted range";
    }

    /**
     * Convert an IPv4 address string to a long value for CIDR comparison.
     */
    private static long ipToLong(String ipAddress) throws Exception {
        InetAddress addr = InetAddress.getByName(ipAddress);
        byte[] octets = addr.getAddress();
        long result = 0;
        for (byte octet : octets) {
            result = (result << 8) | (octet & 0xFF);
        }
        return result;
    }

    private boolean isPrivateIp(String ip) {
        return ip.equals("127.0.0.1")
                || ip.equals("0:0:0:0:0:0:0:1")
                || ip.equals("::1")
                || ip.startsWith("10.")
                || ip.startsWith("172.16.")
                || ip.startsWith("192.168.");
    }

    /**
     * Represents a CIDR range (e.g., 185.220.100.0/24).
     */
    private static class CidrRange {
        final String baseIp;
        final int prefixLength;
        final long networkAddr;
        final long broadcastAddr;

        CidrRange(String baseIp, int prefixLength) {
            this.baseIp = baseIp;
            this.prefixLength = prefixLength;

            try {
                long base = ipToLong(baseIp);
                long mask = -(1L << (32 - prefixLength)); // e.g., /24 → 0xFFFFFF00
                this.networkAddr = base & mask;
                this.broadcastAddr = networkAddr | ~mask & 0xFFFFFFFFL;
            } catch (Exception e) {
                throw new RuntimeException("Invalid CIDR: " + baseIp + "/" + prefixLength, e);
            }
        }

        boolean contains(long ipLong) {
            return ipLong >= networkAddr && ipLong <= broadcastAddr;
        }
    }
}
