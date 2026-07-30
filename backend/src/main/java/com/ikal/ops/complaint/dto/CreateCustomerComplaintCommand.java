package com.ikal.ops.complaint.dto;

import com.ikal.ops.complaint.domain.ComplaintCategory;
import java.util.UUID;

/** Server-validated command for an authenticated customer complaint. */
public record CreateCustomerComplaintCommand(
        UUID brandId,
        UUID orderId,
        ComplaintCategory category,
        String subject,
        String description) {
}
