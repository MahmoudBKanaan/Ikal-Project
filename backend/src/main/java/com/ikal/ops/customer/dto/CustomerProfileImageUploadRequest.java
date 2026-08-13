package com.ikal.ops.customer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CustomerProfileImageUploadRequest(
        @NotBlank String originalFilename,
        @NotBlank String contentType,
        @Positive long sizeBytes) {
}
