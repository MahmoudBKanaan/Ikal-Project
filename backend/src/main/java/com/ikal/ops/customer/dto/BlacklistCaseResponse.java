package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.BlacklistReasonCode;
import com.ikal.ops.customer.domain.BlacklistRecord;
import com.ikal.ops.customer.domain.BlacklistStatus;
import com.ikal.ops.security.ScopeType;
import java.time.Instant;
import java.util.UUID;

public record BlacklistCaseResponse(
        UUID id,
        UUID customerId,
        String customerName,
        String customerEmail,
        String caseName,
        ScopeType scopeType,
        UUID scopeId,
        BlacklistReasonCode reasonCode,
        String reason,
        String evidence,
        BlacklistStatus status,
        Instant startsAt,
        Instant endsAt,
        UUID reviewerId,
        String reviewerEmail,
        UUID createdBy,
        String createdByEmail,
        Instant createdAt,
        Instant updatedAt,
        long version,
        boolean restrictsOrdering) {

    public static BlacklistCaseResponse from(
            BlacklistRecord record,
            String customerName,
            String customerEmail,
            String reviewerEmail,
            String createdByEmail,
            Instant now) {
        return new BlacklistCaseResponse(
                record.getId(),
                record.getCustomerId(),
                customerName,
                customerEmail,
                record.getCaseName(),
                record.getScopeType(),
                record.getScopeId(),
                record.getReasonCode(),
                record.getReason(),
                record.getEvidence(),
                record.getStatus(),
                record.getStartsAt(),
                record.getEndsAt(),
                record.getReviewerId(),
                reviewerEmail,
                record.getCreatedBy(),
                createdByEmail,
                record.getCreatedAt(),
                record.getUpdatedAt(),
                record.getVersion() == null ? 0L : record.getVersion(),
                record.isActive()
                        && (record.getStartsAt() == null || !now.isBefore(record.getStartsAt()))
                        && (record.getEndsAt() == null || now.isBefore(record.getEndsAt())));
    }
}
