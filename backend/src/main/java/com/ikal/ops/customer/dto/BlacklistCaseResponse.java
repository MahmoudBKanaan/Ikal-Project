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
        ScopeType scopeType,
        UUID scopeId,
        BlacklistReasonCode reasonCode,
        String reason,
        String evidence,
        BlacklistStatus status,
        Instant startsAt,
        Instant endsAt,
        UUID reviewerId,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt,
        long version,
        boolean restrictsOrdering) {

    public static BlacklistCaseResponse from(BlacklistRecord record, Instant now) {
        return new BlacklistCaseResponse(
                record.getId(),
                record.getCustomerId(),
                record.getScopeType(),
                record.getScopeId(),
                record.getReasonCode(),
                record.getReason(),
                record.getEvidence(),
                record.getStatus(),
                record.getStartsAt(),
                record.getEndsAt(),
                record.getReviewerId(),
                record.getCreatedBy(),
                record.getCreatedAt(),
                record.getUpdatedAt(),
                record.getVersion() == null ? 0L : record.getVersion(),
                record.isActive()
                        && (record.getStartsAt() == null || !now.isBefore(record.getStartsAt()))
                        && (record.getEndsAt() == null || now.isBefore(record.getEndsAt())));
    }
}
