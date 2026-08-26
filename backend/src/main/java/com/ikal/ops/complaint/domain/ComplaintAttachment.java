package com.ikal.ops.complaint.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "complaint_attachments")
public class ComplaintAttachment {
    @Id @GeneratedValue private UUID id;
    @Column(name = "complaint_id", nullable = false, updatable = false) private UUID complaintId;
    @Column(name = "file_asset_id", nullable = false, updatable = false) private UUID fileAssetId;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected ComplaintAttachment() {}

    public ComplaintAttachment(UUID complaintId, UUID fileAssetId) {
        this.complaintId = Objects.requireNonNull(complaintId);
        this.fileAssetId = Objects.requireNonNull(fileAssetId);
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getComplaintId() { return complaintId; }
    public UUID getFileAssetId() { return fileAssetId; }
    public Instant getCreatedAt() { return createdAt; }
}
