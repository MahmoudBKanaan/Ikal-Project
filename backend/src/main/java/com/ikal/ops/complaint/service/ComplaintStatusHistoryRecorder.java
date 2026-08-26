package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.domain.ComplaintStatusHistory;
import com.ikal.ops.complaint.repository.ComplaintStatusHistoryRepository;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ComplaintStatusHistoryRecorder {
    private final ComplaintStatusHistoryRepository historyRepository;

    public ComplaintStatusHistoryRecorder(ComplaintStatusHistoryRepository historyRepository) {
        this.historyRepository = Objects.requireNonNull(
                historyRepository, "historyRepository is required");
    }

    public void record(
            Complaint complaint,
            ComplaintStatus fromStatus,
            ComplaintStatus toStatus,
            UUID actorUserId,
            String reason,
            Instant occurredAt) {
        Objects.requireNonNull(complaint, "complaint is required");
        Objects.requireNonNull(fromStatus, "fromStatus is required");
        Objects.requireNonNull(toStatus, "toStatus is required");
        Objects.requireNonNull(occurredAt, "occurredAt is required");
        if (fromStatus == toStatus) {
            return;
        }
        historyRepository.save(new ComplaintStatusHistory(
                complaint.getId(), fromStatus, toStatus, actorUserId, reason, occurredAt));
    }
}
