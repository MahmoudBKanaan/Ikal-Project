package com.ikal.ops.complaint.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import java.time.Instant;
import java.util.UUID;

public record ManagementComplaintSummary(
        UUID id,
        UUID customerId,
        UUID orderId,
        UUID brandId,
        ComplaintCategory category,
        String subject,
        String description,
        ComplaintStatus status,
        UUID assignedTo,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant closedAt) {

    public static ManagementComplaintSummary from(Complaint complaint) {
        return new ManagementComplaintSummary(
                complaint.getId(), complaint.getCustomerId(), complaint.getOrderId(),
                complaint.getBrandId(), complaint.getCategory(), complaint.getSubject(),
                complaint.getDescription(), complaint.getStatus(), complaint.getAssignedTo(),
                complaint.getCreatedAt(), complaint.getClosedAt());
    }
}
