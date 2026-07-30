package com.ikal.ops.content.dto;

import com.ikal.ops.content.domain.ContentBlockType;

/** Localized active content block exposed by the public page API. */
public record PublicContentBlockResponse(
        String blockKey,
        String content,
        ContentBlockType type,
        int sortOrder) {
}
