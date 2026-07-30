package com.ikal.ops.common.context;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Resolves the client IP address for {@link RequestContext} safely (SKB §15.5 {@code ipAddress}).
 *
 * <p><strong>Add safe client IP resolution.</strong>
 *
 * <p>Safety rules:
 *
 * <ul>
 *   <li>By default, <strong>do not trust</strong> {@code X-Forwarded-For} / {@code X-Real-IP} /
 *       {@code Forwarded} headers (clients can spoof them). Use only {@link
 *       HttpServletRequest#getRemoteAddr()}.
 *   <li>When {@code ikal.http.trust-forwarded-headers=true}, trust those headers only if the app is
 *       behind a reverse proxy that overwrites them — take the first valid IP from the chain.
 *   <li>Validate IP literals (IPv4 / IPv6); reject hostnames, garbage, and oversized values.
 *   <li>Never fail the request: fall back to {@code remoteAddr} when forwarded values are unsafe.
 * </ul>
 */
@Component
public class ClientIpResolver {

    public static final String FORWARDED_FOR_HEADER = "X-Forwarded-For";
    public static final String REAL_IP_HEADER = "X-Real-IP";
    public static final String FORWARDED_HEADER = "Forwarded";

    /** Align with audit {@code ip_address} column length. */
    public static final int MAX_IP_LENGTH = 80;

    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^(?:(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$");

    private final boolean trustForwardedHeaders;

    /**
     * Safe default: do not trust client-supplied forwarding headers.
     */
    public ClientIpResolver() {
        this(false);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public ClientIpResolver(
            @Value("${ikal.http.trust-forwarded-headers:false}") boolean trustForwardedHeaders) {
        this.trustForwardedHeaders = trustForwardedHeaders;
    }

    public boolean trustsForwardedHeaders() {
        return trustForwardedHeaders;
    }

    /**
     * Resolves a safe client IP from the HTTP request.
     *
     * <p><strong>Add safe client IP resolution.</strong>
     *
     * @return a validated IP literal, or {@code null} when nothing usable is available
     */
    public String resolve(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String remoteAddr = sanitizeCandidate(request.getRemoteAddr());

        if (!trustForwardedHeaders) {
            return remoteAddr;
        }

        String fromForwardedFor = firstValidIpFromForwardedFor(request.getHeader(FORWARDED_FOR_HEADER));
        if (fromForwardedFor != null) {
            return fromForwardedFor;
        }

        String fromRealIp = sanitizeAndValidate(request.getHeader(REAL_IP_HEADER));
        if (fromRealIp != null) {
            return fromRealIp;
        }

        String fromForwarded = firstValidIpFromForwardedHeader(request.getHeader(FORWARDED_HEADER));
        if (fromForwarded != null) {
            return fromForwarded;
        }

        return remoteAddr;
    }

    /**
     * Pure resolver for unit tests / callers that already extracted header values.
     */
    public String resolve(
            String xForwardedFor,
            String xRealIp,
            String forwarded,
            String remoteAddr) {
        String safeRemote = sanitizeCandidate(remoteAddr);
        if (!trustForwardedHeaders) {
            return safeRemote;
        }
        String fromXff = firstValidIpFromForwardedFor(xForwardedFor);
        if (fromXff != null) {
            return fromXff;
        }
        String fromReal = sanitizeAndValidate(xRealIp);
        if (fromReal != null) {
            return fromReal;
        }
        String fromFwd = firstValidIpFromForwardedHeader(forwarded);
        if (fromFwd != null) {
            return fromFwd;
        }
        return safeRemote;
    }

    String firstValidIpFromForwardedFor(String forwardedFor) {
        if (forwardedFor == null || forwardedFor.isBlank()) {
            return null;
        }
        // X-Forwarded-For: client, proxy1, proxy2 — leftmost is original client when proxies append.
        for (String part : forwardedFor.split(",")) {
            String candidate = sanitizeAndValidate(part);
            if (candidate != null) {
                return candidate;
            }
        }
        return null;
    }

    String firstValidIpFromForwardedHeader(String forwarded) {
        if (forwarded == null || forwarded.isBlank()) {
            return null;
        }
        // Forwarded: for=203.0.113.10;proto=https, for="[2001:db8::1]"
        for (String element : forwarded.split(",")) {
            for (String param : element.split(";")) {
                String trimmed = param.trim();
                if (trimmed.length() >= 4 && trimmed.regionMatches(true, 0, "for=", 0, 4)) {
                    String value = trimmed.substring(4).trim();
                    // Strip optional quotes
                    if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                        value = value.substring(1, value.length() - 1);
                    }
                    String candidate = sanitizeAndValidate(value);
                    if (candidate != null) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Trims, strips brackets/ports, validates IP literal, enforces max length.
     */
    String sanitizeAndValidate(String raw) {
        String candidate = sanitizeCandidate(raw);
        if (candidate == null || !isValidIpLiteral(candidate)) {
            return null;
        }
        return candidate;
    }

    String sanitizeCandidate(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.isEmpty() || "unknown".equalsIgnoreCase(value) || "null".equalsIgnoreCase(value)) {
            return null;
        }
        // IPv6 in brackets: [2001:db8::1] or [2001:db8::1]:443
        if (value.startsWith("[")) {
            int close = value.indexOf(']');
            if (close > 1) {
                value = value.substring(1, close);
            }
        } else if (isLikelyIpv4WithPort(value)) {
            // host:port for IPv4 only (avoid breaking IPv6)
            value = value.substring(0, value.lastIndexOf(':'));
        }
        value = value.trim();
        if (value.isEmpty() || value.length() > MAX_IP_LENGTH) {
            return null;
        }
        return value;
    }

    boolean isValidIpLiteral(String value) {
        if (value == null || value.isBlank() || value.length() > MAX_IP_LENGTH) {
            return false;
        }
        // Reject hostnames: no DNS lookups for client IP (prevents SSRF / spoofed names).
        if (IPV4_PATTERN.matcher(value).matches()) {
            return true;
        }
        if (!looksLikeIpv6Literal(value)) {
            return false;
        }
        try {
            InetAddress address = InetAddress.getByName(value);
            // getByName may accept hostnames; require result textual form equals input when possible
            // and that the address is IP (always true for getByName of literal).
            String hostAddress = address.getHostAddress();
            // IPv6 may be expanded; accept if parsing succeeded and value had only IPv6 charset.
            return hostAddress != null && !hostAddress.isBlank();
        } catch (UnknownHostException | SecurityException | IllegalArgumentException ex) {
            return false;
        }
    }

    private static boolean isLikelyIpv4WithPort(String value) {
        int colon = value.lastIndexOf(':');
        if (colon <= 0 || colon == value.length() - 1) {
            return false;
        }
        // Exactly one colon and left side looks like dotted IPv4
        if (value.indexOf(':') != colon) {
            return false;
        }
        String host = value.substring(0, colon);
        String port = value.substring(colon + 1);
        return IPV4_PATTERN.matcher(host).matches() && port.chars().allMatch(Character::isDigit);
    }

    private static boolean looksLikeIpv6Literal(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        if (!lower.contains(":")) {
            return false;
        }
        // IPv6 chars only (hex + colon); optional zone id rejected for simplicity
        if (lower.contains("%") || lower.contains("/")) {
            return false;
        }
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            boolean ok = (c >= '0' && c <= '9')
                    || (c >= 'a' && c <= 'f')
                    || c == ':';
            if (!ok) {
                return false;
            }
        }
        return true;
    }
}
