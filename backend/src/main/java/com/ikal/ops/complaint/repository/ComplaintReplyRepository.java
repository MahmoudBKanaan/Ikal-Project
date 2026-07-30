package com.ikal.ops.complaint.repository;

import com.ikal.ops.complaint.domain.ComplaintReply;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintReplyRepository extends JpaRepository<ComplaintReply, UUID> {
    List<ComplaintReply> findByComplaintIdOrderByCreatedAtAscIdAsc(UUID complaintId);

    List<ComplaintReply> findByComplaintIdAndCustomerVisibleTrueOrderByCreatedAtAscIdAsc(
            UUID complaintId);
}
