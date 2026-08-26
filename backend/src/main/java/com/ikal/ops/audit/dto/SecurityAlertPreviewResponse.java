package com.ikal.ops.audit.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Bounded header projection that excludes sensitive security-event detail fields. */
public record SecurityAlertPreviewResponse(
        UUID id,
        String eventType,
        String riskLevel,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt) {

    public SecurityAlertPreviewResponse {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(eventType, "eventType is required");
        Objects.requireNonNull(riskLevel, "riskLevel is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public static SecurityAlertPreviewResponse from(SecurityEventResponse event) {
        Objects.requireNonNull(event, "event is required");
        return new SecurityAlertPreviewResponse(
                event.id(), event.eventType(), event.riskLevel(), event.createdAt());
    }
}
