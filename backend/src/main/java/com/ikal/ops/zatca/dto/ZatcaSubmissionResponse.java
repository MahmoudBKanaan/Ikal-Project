package com.ikal.ops.zatca.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ZatcaSubmissionResponse(
        UUID id,
        UUID invoiceId,
        String status,
        String outcome,
        String externalReference,
        String payloadSha256,
        int attemptCount,
        Instant nextRetryAt,
        List<String> validationViolations) {
}
