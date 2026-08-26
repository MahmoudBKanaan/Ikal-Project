package com.ikal.ops.complaint.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.domain.ComplaintStatusHistory;
import java.time.Instant;
import java.util.UUID;

public record ManagementComplaintStatusHistoryEntry(
        UUID id,
        ComplaintStatus fromStatus,
        ComplaintStatus toStatus,
        UUID changedBy,
        String reason,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant changedAt) {

    public static ManagementComplaintStatusHistoryEntry from(ComplaintStatusHistory history) {
        return new ManagementComplaintStatusHistoryEntry(
                history.getId(),
                history.getFromStatus(),
                history.getToStatus(),
                history.getChangedBy(),
                history.getReason(),
                history.getChangedAt());
    }
}
