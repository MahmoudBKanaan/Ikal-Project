package com.ikal.ops.file.dto;

import com.ikal.ops.file.domain.FilePurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateUploadRequest(
        @NotBlank String originalFilename,
        @NotBlank String contentType,
        @PositiveOrZero long sizeBytes,
        @NotNull FilePurpose purpose) {
}
