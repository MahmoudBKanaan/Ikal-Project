package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.PrivacyRequest;
import com.ikal.ops.customer.domain.PrivacyRequestOutcome;
import com.ikal.ops.customer.domain.PrivacyRequestStatus;
import com.ikal.ops.customer.domain.PrivacyRequestType;
import java.time.Instant;
import java.util.UUID;

public record CustomerPrivacyRequestResponse(
        UUID id,
        UUID customerId,
        PrivacyRequestType requestType,
        PrivacyRequestStatus status,
        PrivacyRequestOutcome outcome,
        String notes,
        String resolutionNotes,
        Instant submittedAt,
        Instant resolvedAt,
        Long version) {

    public static CustomerPrivacyRequestResponse from(PrivacyRequest request) {
        return new CustomerPrivacyRequestResponse(
                request.getId(),
                request.getCustomerId(),
                request.getRequestType(),
                request.getStatus(),
                request.getOutcome(),
                request.getNotes(),
                request.getResolutionNotes(),
                request.getSubmittedAt(),
                request.getResolvedAt(),
                request.getVersion());
    }
}
