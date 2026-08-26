package com.ikal.ops.content.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.content.dto.PublicLegalDocumentResponse;
import com.ikal.ops.content.dto.PublicPageResponse;
import com.ikal.ops.content.service.PublicLegalDocumentQueryService;
import com.ikal.ops.content.service.PublicPageQueryService;
import java.util.List;
import java.util.Objects;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Anonymous, localized read boundary for SKB public CMS content. */
@RestController
@RequestMapping("/api/v1/public")
public class PublicContentController {
    private final PublicPageQueryService pages;
    private final PublicLegalDocumentQueryService legalDocuments;

    public PublicContentController(
            PublicPageQueryService pages,
            PublicLegalDocumentQueryService legalDocuments) {
        this.pages = Objects.requireNonNull(pages, "pages is required");
        this.legalDocuments = Objects.requireNonNull(
                legalDocuments, "legalDocuments is required");
    }

    @GetMapping("/pages/{slug}")
    public ApiResponse<PublicPageResponse> getPage(@PathVariable String slug) {
        return ApiResponse.success(pages.getBySlug(slug, locale()));
    }

    @GetMapping("/legal-documents")
    public ApiResponse<List<PublicLegalDocumentResponse>> listLegalDocuments() {
        return ApiResponse.success(legalDocuments.listPublished(locale()));
    }

    @GetMapping("/legal-documents/{type}")
    public ApiResponse<PublicLegalDocumentResponse> getLegalDocument(
            @PathVariable String type) {
        return ApiResponse.success(legalDocuments.getByType(type, locale()));
    }

    private static String locale() {
        return RequestContextHolder.get().map(context -> context.locale())
                .orElse(ApiMeta.DEFAULT_LOCALE);
    }
}
