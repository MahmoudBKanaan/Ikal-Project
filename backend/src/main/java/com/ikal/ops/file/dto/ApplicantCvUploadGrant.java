package com.ikal.ops.file.dto;

import java.util.UUID;

/** One-time public CV upload capability; the plaintext completion token is never persisted. */
public record ApplicantCvUploadGrant(
        UUID uploadRequestId,
        String completionToken,
        String safeDisplayFilename,
        SignedUploadUrl upload) {
}
