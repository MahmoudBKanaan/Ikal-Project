package com.ikal.ops.hr.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.domain.HRRequestType;
import java.time.Instant;
import java.util.UUID;

/** Company-scoped management projection of an HR request. */
public record HRRequestResponse(
        UUID id,
        UUID employeeId,
        HRRequestType type,
        String title,
        String description,
        HRRequestStatus status,
        UUID reviewedBy,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant reviewedAt) {

    @Override
    public String toString() {
        return "HRRequestResponse[id=" + id + ", employeeId=" + employeeId + ", type=" + type
                + ", title=[REDACTED], description=[REDACTED], status=" + status
                + ", reviewedBy=" + reviewedBy + ", createdAt=" + createdAt
                + ", reviewedAt=" + reviewedAt + "]";
    }
}
