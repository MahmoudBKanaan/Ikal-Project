package com.ikal.ops.file.dto;

import com.ikal.ops.file.domain.FilePurpose;
import java.util.UUID;

public record UploadRequestResponse(
        UUID uploadRequestId,
        String safeDisplayFilename,
        FilePurpose purpose,
        SignedUploadUrl upload) {
}
