package com.ikal.ops.hr.dto;

import com.ikal.ops.hr.domain.DocumentStatus;
import com.ikal.ops.hr.domain.DocumentType;
import java.time.LocalDate;
import java.util.UUID;

/** Permissioned metadata projection; no storage key, file contents, or signed URL. */
public record EmployeeDocumentResponse(
        UUID id,
        UUID employeeId,
        DocumentType type,
        UUID fileId,
        DocumentStatus status,
        LocalDate expiresAt) {
}
