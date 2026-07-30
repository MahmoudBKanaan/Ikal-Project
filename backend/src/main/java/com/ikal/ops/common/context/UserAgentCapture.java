package com.ikal.ops.common.context;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Captures the HTTP {@code User-Agent} header safely for {@link RequestContext} (SKB §15.5
 * {@code userAgent}).
 *
 * <p><strong>Add safe user-agent capture.</strong>
 *
 * <p>Safety rules:
 *
 * <ul>
 *   <li>Read only the standard {@code User-Agent} header (no alternate spoof sources).
 *   <li>Strip ASCII control characters (including CR/LF) to prevent log/header injection.
 *   <li>Collapse runs of whitespace; trim ends.
 *   <li>Enforce a maximum length so audit/log storage and abuse payloads stay bounded.
 *   <li>Never fail the request: blank/missing/unsafe values become {@code null}.
 * </ul>
 */
@Component
public class UserAgentCapture {

    public static final String USER_AGENT_HEADER = "User-Agent";

    /**
     * Maximum stored length for a captured user-agent (bounded for audit/logs).
     */
    public static final int MAX_USER_AGENT_LENGTH = 512;

    /**
     * Captures and sanitizes the request {@code User-Agent}.
     *
     * <p><strong>Add safe user-agent capture.</strong>
     *
     * @return sanitized user-agent string, or {@code null} when absent/blank after sanitization
     */
    public String capture(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        return sanitize(request.getHeader(USER_AGENT_HEADER));
    }

    /**
     * Sanitizes a raw user-agent value for safe storage and logging.
     *
     * <p><strong>Add safe user-agent capture.</strong>
     *
     * @param raw header value (may be null)
     * @return sanitized value, or {@code null} if unusable
     */
    public String sanitize(String raw) {
        if (raw == null) {
            return null;
        }

        StringBuilder builder = new StringBuilder(Math.min(raw.length(), MAX_USER_AGENT_LENGTH));
        boolean lastWasSpace = false;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            // Strip C0 controls and DEL (includes \r \n \t \0) — block log injection.
            if (c <= 0x1F || c == 0x7F || Character.isISOControl(c)) {
                continue;
            }
            if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
                if (builder.isEmpty() || lastWasSpace) {
                    continue;
                }
                builder.append(' ');
                lastWasSpace = true;
            } else {
                builder.append(c);
                lastWasSpace = false;
                if (builder.length() >= MAX_USER_AGENT_LENGTH) {
                    break;
                }
            }
        }

        int end = builder.length();
        while (end > 0 && builder.charAt(end - 1) == ' ') {
            end--;
        }
        if (end == 0) {
            return null;
        }
        if (end < builder.length()) {
            builder.setLength(end);
        }
        return builder.toString();
    }
}
