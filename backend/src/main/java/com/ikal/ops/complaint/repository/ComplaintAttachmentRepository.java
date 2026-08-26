package com.ikal.ops.complaint.repository;

import com.ikal.ops.complaint.domain.ComplaintAttachment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintAttachmentRepository extends JpaRepository<ComplaintAttachment, UUID> {
    long countByComplaintId(UUID complaintId);
    boolean existsByFileAssetId(UUID fileAssetId);
    List<ComplaintAttachment> findAllByComplaintIdOrderByCreatedAtAsc(UUID complaintId);
    Optional<ComplaintAttachment> findByIdAndComplaintId(UUID id, UUID complaintId);
}
