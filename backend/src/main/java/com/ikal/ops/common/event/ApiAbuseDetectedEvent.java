package com.ikal.ops.common.event;

import java.util.Objects;

/** Safe cross-module signal: contains no IP, token, credential, or rate-limit bucket subject. */
public record ApiAbuseDetectedEvent(Type type) {
    public ApiAbuseDetectedEvent {
        Objects.requireNonNull(type, "type is required");
    }

    public enum Type {
        RATE_LIMIT_EXCEEDED("api.abuse.rate_limit_exceeded", "medium"),
        CAPTCHA_REJECTED("api.abuse.captcha_rejected", "medium");

        private final String eventType;
        private final String riskLevel;
        Type(String eventType, String riskLevel) { this.eventType = eventType; this.riskLevel = riskLevel; }
        public String eventType() { return eventType; }
        public String riskLevel() { return riskLevel; }
    }
}
