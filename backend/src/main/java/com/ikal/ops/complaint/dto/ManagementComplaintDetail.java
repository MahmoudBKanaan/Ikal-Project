package com.ikal.ops.complaint.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintManagementAction;
import com.ikal.ops.complaint.domain.ComplaintPriority;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.service.ComplaintAllowedActions;
import com.ikal.ops.customer.domain.Customer;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Full complaint projection loaded only after an explicit, scoped management read. */
public record ManagementComplaintDetail(
        UUID id,
        UUID customerId,
        String customerName,
        String customerEmail,
        String customerPhone,
        UUID orderId,
        UUID brandId,
        ComplaintCategory category,
        String subject,
        String description,
        ComplaintStatus status,
        ComplaintPriority priority,
        UUID assignedTo,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant closedAt,
        List<ComplaintManagementAction> validActions,
        List<ManagementComplaintMessage> messages,
        List<ManagementComplaintStatusHistoryEntry> statusHistory,
        List<ComplaintAttachmentDtos.AttachmentResponse> attachments) {

    public ManagementComplaintDetail {
        validActions = List.copyOf(validActions);
        messages = List.copyOf(messages);
        statusHistory = List.copyOf(statusHistory);
        attachments = List.copyOf(attachments);
    }

    public static ManagementComplaintDetail from(
            Complaint complaint,
            Customer customer,
            List<ManagementComplaintMessage> messages,
            List<ManagementComplaintStatusHistoryEntry> statusHistory,
            List<ComplaintAttachmentDtos.AttachmentResponse> attachments) {
        return new ManagementComplaintDetail(
                complaint.getId(), complaint.getCustomerId(),
                customer == null ? null : customer.getFullName(),
                customer == null ? null : customer.getEmail(),
                customer == null ? null : customer.getPhone(),
                complaint.getOrderId(),
                complaint.getBrandId(), complaint.getCategory(), complaint.getSubject(),
                complaint.getDescription(), complaint.getStatus(),
                ComplaintPriority.fromStatus(complaint.getStatus()), complaint.getAssignedTo(),
                complaint.getCreatedAt(), complaint.getClosedAt(),
                ComplaintAllowedActions.forComplaint(complaint),
                messages, statusHistory, attachments);
    }
}
