package com.ikal.ops.file.dto;

import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import java.time.Instant;
import java.util.UUID;

/** Safe metadata projection; internal object-storage keys and original client paths are excluded. */
public record FileAssetResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID legalEntityId,
        UUID brandId,
        String safeDisplayFilename,
        String contentType,
        long sizeBytes,
        FilePurpose purpose,
        FileScanStatus scanStatus,
        FileStatus status,
        UUID uploadedBy,
        Instant uploadedAt) {
}
