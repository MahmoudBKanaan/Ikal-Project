package com.ikal.ops.complaint.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.util.UUID;
import com.ikal.ops.complaint.domain.Complaint;

/** Safe customer-facing complaint list projection. */
public record CustomerComplaintSummary(
        UUID id,
        UUID orderId,
        UUID brandId,
        String category,
        String subject,
        String status,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant closedAt) {

    public static CustomerComplaintSummary from(Complaint complaint) {
        return new CustomerComplaintSummary(
                complaint.getId(), complaint.getOrderId(), complaint.getBrandId(),
                complaint.getCategory().name(), complaint.getSubject(),
                complaint.getStatus().name(), complaint.getCreatedAt(), complaint.getClosedAt());
    }
}
