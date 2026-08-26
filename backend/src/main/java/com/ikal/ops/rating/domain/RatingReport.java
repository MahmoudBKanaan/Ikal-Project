package com.ikal.ops.rating.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "rating_reports")
public class RatingReport extends BaseEntity {
    @Column(name="rating_id", nullable=false, updatable=false) private UUID ratingId;
    @Column(name="reporter_customer_id", nullable=false, updatable=false) private UUID reporterCustomerId;
    @Column(name="reason", nullable=false, length=1000) private String reason;
    @Enumerated(EnumType.STRING) @Column(name="status", nullable=false, length=20) private RatingReportStatus status;
    @Column(name="reviewed_by") private UUID reviewedBy;
    @Column(name="reviewed_at") private Instant reviewedAt;
    protected RatingReport() {}
    public RatingReport(UUID ratingId, UUID reporterCustomerId, String reason) {
        this.ratingId=Objects.requireNonNull(ratingId); this.reporterCustomerId=Objects.requireNonNull(reporterCustomerId);
        this.reason=requireReason(reason); this.status=RatingReportStatus.OPEN;
    }
    public void review(UUID actor, Instant at) { status=RatingReportStatus.REVIEWED; reviewedBy=Objects.requireNonNull(actor); reviewedAt=Objects.requireNonNull(at); }
    public UUID getRatingId(){return ratingId;} public UUID getReporterCustomerId(){return reporterCustomerId;}
    public String getReason(){return reason;} public RatingReportStatus getStatus(){return status;}
    public UUID getReviewedBy(){return reviewedBy;} public Instant getReviewedAt(){return reviewedAt;}
    private static String requireReason(String value) { if(value==null || value.isBlank()) throw new IllegalArgumentException("reason is required"); String v=value.trim(); if(v.length()>1000 || DangerousHtmlDetection.containsDangerousHtml(v) || v.chars().anyMatch(Character::isISOControl)) throw new IllegalArgumentException("reason is invalid"); return v; }
}
