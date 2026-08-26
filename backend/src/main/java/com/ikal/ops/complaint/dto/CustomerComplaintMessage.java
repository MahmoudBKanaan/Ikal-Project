package com.ikal.ops.complaint.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.complaint.domain.ComplaintReply;
import java.time.Instant;
import java.util.UUID;

/** Customer-visible reply only. Staff-only notes and author user IDs are omitted. */
public record CustomerComplaintMessage(
        UUID id,
        String authorRole,
        String body,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt) {

    public static CustomerComplaintMessage from(ComplaintReply reply, UUID customerAppUserId) {
        boolean customerAuthor = customerAppUserId != null
                && customerAppUserId.equals(reply.getAuthorUserId());
        return new CustomerComplaintMessage(
                reply.getId(),
                customerAuthor ? "CUSTOMER" : "STAFF",
                reply.getBody(),
                reply.getCreatedAt());
    }
}
