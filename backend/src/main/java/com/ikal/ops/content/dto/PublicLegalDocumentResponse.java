package com.ikal.ops.content.dto;

import com.ikal.ops.content.domain.LegalDocumentType;
import java.time.Instant;

/** Localized current legal document exposed to public clients. */
public record PublicLegalDocumentResponse(
        LegalDocumentType type,
        String version,
        String title,
        String body,
        Instant publishedAt) {
}
