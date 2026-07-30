package com.ikal.ops.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoogleOAuthAttachmentRequest(
        @NotBlank @Size(max = 8192) String idToken) {
}
