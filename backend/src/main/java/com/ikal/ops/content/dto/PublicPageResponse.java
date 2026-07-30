package com.ikal.ops.content.dto;

import com.ikal.ops.content.domain.PageType;
import java.time.Instant;
import java.util.List;

/** Localized published-page projection; bilingual management fields are intentionally omitted. */
public record PublicPageResponse(
        String slug,
        String title,
        PageType pageType,
        Instant publishedAt,
        List<PublicContentBlockResponse> contentBlocks) {

    public PublicPageResponse {
        contentBlocks = List.copyOf(contentBlocks);
    }
}
