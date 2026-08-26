package com.ikal.ops.complaint.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.complaint.domain.ComplaintReply;
import java.time.Instant;
import java.util.UUID;

/** Ordered staff/customer-visible reply projection for management detail. */
public record ManagementComplaintMessage(
        UUID id,
        UUID authorUserId,
        String body,
        boolean customerVisible,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt) {

    public static ManagementComplaintMessage from(ComplaintReply reply) {
        return new ManagementComplaintMessage(
                reply.getId(),
                reply.getAuthorUserId(),
                reply.getBody(),
                reply.isCustomerVisible(),
                reply.getCreatedAt());
    }
}
