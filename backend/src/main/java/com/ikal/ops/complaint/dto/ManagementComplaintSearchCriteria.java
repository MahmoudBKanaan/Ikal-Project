package com.ikal.ops.complaint.dto;

import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import java.time.LocalDate;
import java.util.UUID;

public record ManagementComplaintSearchCriteria(
        UUID brandId,
        UUID customerId,
        UUID assignedTo,
        ComplaintCategory category,
        ComplaintStatus status,
        boolean operationalOnly,
        String query,
        LocalDate createdFrom,
        LocalDate createdTo) {
    public ManagementComplaintSearchCriteria {
        if (operationalOnly && status != null) {
            throw new IllegalArgumentException(
                    "status and operationalOnly cannot be combined");
        }
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new IllegalArgumentException("createdFrom must be on or before createdTo");
        }
    }
}
