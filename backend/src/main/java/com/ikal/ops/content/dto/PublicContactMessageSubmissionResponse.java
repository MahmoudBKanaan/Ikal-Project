package com.ikal.ops.content.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.content.domain.ContactMessageStatus;
import java.time.Instant;
import java.util.UUID;

/** Minimal public receipt that excludes sender PII, tenant data and message content. */
public record PublicContactMessageSubmissionResponse(
        UUID id, ContactMessageStatus status,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant submittedAt) {
}
