package com.ikal.ops.complaint.repository;

import com.ikal.ops.complaint.domain.ComplaintStatusHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintStatusHistoryRepository
        extends JpaRepository<ComplaintStatusHistory, UUID> {
    List<ComplaintStatusHistory> findByComplaintIdOrderByChangedAtAscIdAsc(UUID complaintId);
}
