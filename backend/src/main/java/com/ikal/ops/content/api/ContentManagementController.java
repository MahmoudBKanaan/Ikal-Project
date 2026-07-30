package com.ikal.ops.content.api;

import static com.ikal.ops.content.dto.ContentManagementDtos.BannerResponse;
import static com.ikal.ops.content.dto.ContentManagementDtos.ContentBlockResponse;
import static com.ikal.ops.content.dto.ContentManagementDtos.FaqResponse;
import static com.ikal.ops.content.dto.ContentManagementDtos.LegalDocumentResponse;
import static com.ikal.ops.content.dto.ContentManagementDtos.PageResponse;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.content.dto.ContentManagementDtos.BannerRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.ContentBlockRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.ContentBlockUpdateRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.FaqRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.LegalDocumentRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.PageRequest;
import com.ikal.ops.content.service.ContentManagementService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/content")
public class ContentManagementController {
    private final ContentManagementService content;

    public ContentManagementController(ContentManagementService content) {
        this.content = Objects.requireNonNull(content, "content is required");
    }

    @GetMapping("/pages") @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<List<PageResponse>> listPages(CurrentUser user,
            @RequestParam(required = false) String query) {
        List<PageResponse> result = (query == null
                ? content.listPages(user)
                : content.listPages(query, user)).stream().map(PageResponse::from).toList();
        return ApiResponse.success(result);
    }

    @PostMapping("/pages") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<PageResponse> createPage(CurrentUser user, @Valid @RequestBody PageRequest request) {
        return ApiResponse.success(PageResponse.from(content.createPage(
                request.slug(), request.titleEn(), request.titleAr(), request.pageType(), user)));
    }

    @PatchMapping("/pages/{id}") @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<PageResponse> updatePage(@PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody PageRequest request) {
        return ApiResponse.success(PageResponse.from(content.updatePage(id, request.slug(),
                request.titleEn(), request.titleAr(), request.pageType(), user)));
    }

    @PostMapping("/pages/{id}/publish") @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<PageResponse> publishPage(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(PageResponse.from(content.publishPage(id, user)));
    }

    @PostMapping("/blocks") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<ContentBlockResponse> createBlock(CurrentUser user,
            @Valid @RequestBody ContentBlockRequest request) {
        return ApiResponse.success(ContentBlockResponse.from(content.createContentBlock(request.pageId(),
                request.blockKey(), request.contentEn(), request.contentAr(), request.type(),
                request.sortOrder(), user)));
    }

    @PatchMapping("/blocks/{id}") @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<ContentBlockResponse> updateBlock(@PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody ContentBlockUpdateRequest request) {
        return ApiResponse.success(ContentBlockResponse.from(content.updateContentBlock(id,
                request.blockKey(), request.contentEn(), request.contentAr(), request.type(),
                request.sortOrder(), user)));
    }

    @PostMapping("/banners") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<BannerResponse> createBanner(CurrentUser user,
            @Valid @RequestBody BannerRequest request) {
        return ApiResponse.success(BannerResponse.from(content.createBanner(request.brandId(),
                request.titleEn(), request.titleAr(), request.imageFileId(), request.targetUrl(), user)));
    }

    @PatchMapping("/banners/{id}") @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<BannerResponse> updateBanner(@PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody BannerRequest request) {
        return ApiResponse.success(BannerResponse.from(content.updateBanner(id, request.brandId(),
                request.titleEn(), request.titleAr(), request.imageFileId(), request.targetUrl(), user)));
    }

    @PostMapping("/faqs") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<FaqResponse> createFaq(CurrentUser user, @Valid @RequestBody FaqRequest request) {
        return ApiResponse.success(FaqResponse.from(content.createFaq(request.questionEn(),
                request.questionAr(), request.answerEn(), request.answerAr(), request.sortOrder(), user)));
    }

    @PatchMapping("/faqs/{id}") @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<FaqResponse> updateFaq(@PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody FaqRequest request) {
        return ApiResponse.success(FaqResponse.from(content.updateFaq(id, request.questionEn(),
                request.questionAr(), request.answerEn(), request.answerAr(), request.sortOrder(), user)));
    }

    @PostMapping("/legal-documents") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<LegalDocumentResponse> createLegalDocument(CurrentUser user,
            @Valid @RequestBody LegalDocumentRequest request) {
        return ApiResponse.success(LegalDocumentResponse.from(content.createLegalDocument(request.type(),
                request.version(), request.titleEn(), request.titleAr(), request.bodyEn(), request.bodyAr(), user)));
    }

    @PatchMapping("/legal-documents/{id}") @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<LegalDocumentResponse> updateLegalDocument(@PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody LegalDocumentRequest request) {
        return ApiResponse.success(LegalDocumentResponse.from(content.updateLegalDocument(id,
                request.version(), request.titleEn(), request.titleAr(), request.bodyEn(), request.bodyAr(), user)));
    }
}
