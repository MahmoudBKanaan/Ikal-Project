package com.ikal.ops.recruitment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PublicCvUploadCompletionRequest(
        @NotBlank @Size(max = 256) String completionToken) {
}
