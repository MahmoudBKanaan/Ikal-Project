package com.ikal.ops.complaint.dto;

import com.ikal.ops.complaint.domain.ComplaintReply;
import java.time.Instant;
import java.util.UUID;

public record ComplaintReplyResponse(
        UUID id,
        UUID complaintId,
        UUID authorUserId,
        String body,
        boolean customerVisible,
        Instant createdAt) {
    public static ComplaintReplyResponse from(ComplaintReply reply) {
        return new ComplaintReplyResponse(
                reply.getId(), reply.getComplaintId(), reply.getAuthorUserId(), reply.getBody(),
                reply.isCustomerVisible(), reply.getCreatedAt());
    }
}
