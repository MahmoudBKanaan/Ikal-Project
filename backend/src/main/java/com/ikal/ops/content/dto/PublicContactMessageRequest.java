package com.ikal.ops.content.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Anonymous contact form; tenant, status, timestamps and identity are server-owned. */
public record PublicContactMessageRequest(
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank @Size(max = 255) String senderName,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @Size(max = 50) String senderPhone,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @Email @Size(max = 255) String senderEmail,
        @Size(max = 255) String subject,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank @Size(max = 5000) String messageBody,
        @Size(max = 500) String sourcePage,
        @Size(max = 100) String sourceApp,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @Size(max = 4096) String captchaToken,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @Size(max = 255) String website) {

    @Override
    public String toString() {
        return "PublicContactMessageRequest[senderName=[REDACTED], senderPhone=[REDACTED], "
                + "senderEmail=[REDACTED], subject=[REDACTED], messageBody=[REDACTED], "
                + "sourcePage=" + sourcePage + ", sourceApp=" + sourceApp
                + ", captchaToken=[REDACTED], website=[REDACTED]]";
    }
}
