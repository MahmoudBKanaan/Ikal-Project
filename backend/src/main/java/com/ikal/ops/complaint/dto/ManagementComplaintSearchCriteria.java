package com.ikal.ops.complaint.dto;

import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import java.util.UUID;

public record ManagementComplaintSearchCriteria(
        UUID brandId,
        UUID customerId,
        UUID assignedTo,
        ComplaintCategory category,
        ComplaintStatus status,
        String query) {
}
