package com.ikal.ops.recruitment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record PublicCvUploadRequest(
        @NotNull UUID jobPostId,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank @Size(max = 255) String originalFilename,
        @NotBlank @Size(max = 255) String contentType,
        @Positive long sizeBytes,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @Size(max = 4096) String captchaToken) {

    @Override
    public String toString() {
        return "PublicCvUploadRequest[jobPostId=" + jobPostId
                + ", originalFilename=[REDACTED], contentType=" + contentType
                + ", sizeBytes=" + sizeBytes + ", captchaToken=[REDACTED]]";
    }
}
