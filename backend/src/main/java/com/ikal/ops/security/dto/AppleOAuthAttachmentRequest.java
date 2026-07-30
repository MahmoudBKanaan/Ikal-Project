package com.ikal.ops.security.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Mobile Sign in with Apple attachment request. Nonce must match the signed token claim. */
public record AppleOAuthAttachmentRequest(
        @NotBlank @Size(max = 8192) String idToken,
        @NotBlank @Size(max = 255) @NoControlCharacters String nonce) {
}
