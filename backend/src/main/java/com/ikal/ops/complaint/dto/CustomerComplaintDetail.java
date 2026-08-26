package com.ikal.ops.complaint.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.complaint.domain.Complaint;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Own-complaint projection: current status, customer-visible thread, scanned attachments. */
public record CustomerComplaintDetail(
        UUID id,
        UUID orderId,
        UUID brandId,
        String category,
        String subject,
        String description,
        String status,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant closedAt,
        List<CustomerComplaintMessage> messages,
        List<ComplaintAttachmentDtos.AttachmentResponse> attachments) {

    public CustomerComplaintDetail {
        messages = List.copyOf(messages);
        attachments = List.copyOf(attachments);
    }

    public static CustomerComplaintDetail from(
            Complaint complaint,
            List<CustomerComplaintMessage> messages,
            List<ComplaintAttachmentDtos.AttachmentResponse> attachments) {
        return new CustomerComplaintDetail(
                complaint.getId(),
                complaint.getOrderId(),
                complaint.getBrandId(),
                complaint.getCategory().name(),
                complaint.getSubject(),
                complaint.getDescription(),
                complaint.getStatus().name(),
                complaint.getCreatedAt(),
                complaint.getClosedAt(),
                messages,
                attachments);
    }
}
