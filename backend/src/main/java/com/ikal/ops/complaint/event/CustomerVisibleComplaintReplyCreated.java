package com.ikal.ops.complaint.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable notification hook emitted after a customer-visible complaint reply is stored. */
public record CustomerVisibleComplaintReplyCreated(
        UUID complaintId,
        UUID customerId,
        UUID actorUserId,
        Instant occurredAt) {
    public CustomerVisibleComplaintReplyCreated {
        Objects.requireNonNull(complaintId, "complaintId is required");
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(occurredAt, "occurredAt is required");
    }
}
