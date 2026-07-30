package com.ikal.ops.recruitment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Unauthenticated job-application form; status, tenant and timestamps are server-owned. */
public record PublicJobApplicationRequest(
        @NotNull UUID jobPostId,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank @Size(max = 255) String applicantName,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank @Email @Size(max = 255) String applicantEmail,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank @Size(max = 50) String applicantPhone,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) UUID cvFileId,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @Size(max = 5000) String coverLetter,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @Size(max = 4096) String captchaToken) {

    @Override
    public String toString() {
        return "PublicJobApplicationRequest[jobPostId=" + jobPostId
                + ", applicantName=[REDACTED], applicantEmail=[REDACTED], "
                + "applicantPhone=[REDACTED], cvFileId=" + cvFileId
                + ", coverLetter=[REDACTED], captchaToken=[REDACTED]]";
    }
}
