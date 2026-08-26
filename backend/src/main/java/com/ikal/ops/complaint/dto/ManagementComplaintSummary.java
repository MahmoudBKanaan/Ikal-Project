package com.ikal.ops.complaint.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintManagementAction;
import com.ikal.ops.complaint.domain.ComplaintPriority;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.service.ComplaintAllowedActions;
import com.ikal.ops.complaint.service.ComplaintSnippetMasker;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ManagementComplaintSummary(
        UUID id,
        UUID customerId,
        UUID orderId,
        UUID brandId,
        ComplaintCategory category,
        String subject,
        String descriptionSnippet,
        ComplaintStatus status,
        ComplaintPriority priority,
        UUID assignedTo,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant closedAt,
        List<ComplaintManagementAction> validActions) {

    public ManagementComplaintSummary {
        validActions = List.copyOf(validActions);
    }

    public static ManagementComplaintSummary from(Complaint complaint) {
        return new ManagementComplaintSummary(
                complaint.getId(), complaint.getCustomerId(), complaint.getOrderId(),
                complaint.getBrandId(), complaint.getCategory(), complaint.getSubject(),
                ComplaintSnippetMasker.snippet(complaint.getDescription()),
                complaint.getStatus(), ComplaintPriority.fromStatus(complaint.getStatus()),
                complaint.getAssignedTo(), complaint.getCreatedAt(), complaint.getClosedAt(),
                ComplaintAllowedActions.forComplaint(complaint));
    }
}
