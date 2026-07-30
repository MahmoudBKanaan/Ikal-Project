package com.ikal.ops.hr.dto;

import com.ikal.ops.hr.domain.DocumentType;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.UUID;

/** Metadata registration command; file bytes remain owned by the File module. */
public record CreateEmployeeDocumentRequest(
        @NotNull DocumentType type,
        @NotNull UUID fileId,
        LocalDate expiresAt) {
}
