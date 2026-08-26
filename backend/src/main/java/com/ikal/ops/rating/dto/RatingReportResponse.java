package com.ikal.ops.rating.dto;

import com.ikal.ops.rating.domain.RatingReport;
import com.ikal.ops.rating.domain.RatingReportStatus;
import java.time.Instant;
import java.util.UUID;

public record RatingReportResponse(UUID id, String reason, RatingReportStatus status,
        Instant createdAt, Instant reviewedAt) {
    public static RatingReportResponse from(RatingReport report) { return new RatingReportResponse(report.getId(), report.getReason(), report.getStatus(), report.getCreatedAt(), report.getReviewedAt()); }
}
