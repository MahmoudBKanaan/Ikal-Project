package com.ikal.ops.content.api;

import static com.ikal.ops.content.dto.ContentManagementDtos.BannerResponse;
import static com.ikal.ops.content.dto.ContentManagementDtos.ContentBlockResponse;
import static com.ikal.ops.content.dto.ContentManagementDtos.FaqResponse;
import static com.ikal.ops.content.dto.ContentManagementDtos.LegalDocumentResponse;
import static com.ikal.ops.content.dto.ContentManagementDtos.PageResponse;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.content.dto.ContentManagementDtos.BannerRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.ContentBlockCreateRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.ContentBlockReorderRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.ContentBlockUpdateRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.PageDetailResponse;
import com.ikal.ops.content.dto.ContentManagementDtos.PagePreviewResponse;
import com.ikal.ops.content.dto.ContentManagementDtos.FaqRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.LegalDocumentRequest;
import com.ikal.ops.content.dto.ContentManagementDtos.PageRequest;
import com.ikal.ops.content.service.ContentManagementService;
import com.ikal.ops.content.service.ContentWorkflowService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/content")
public class ContentManagementController {
    private final ContentManagementService content;
    private final ContentWorkflowService workflow;

    public ContentManagementController(ContentManagementService content) {
        this(content, null);
    }

    @Autowired
    public ContentManagementController(ContentManagementService content, ContentWorkflowService workflow) {
        this.content = Objects.requireNonNull(content, "content is required");
        this.workflow = workflow;
    }

    @GetMapping("/pages")
    @Operation(operationId = "listContentPages")
    @PreAuthorize("hasAnyAuthority('content.manage','content.publish','content.preview','content.read')")
    public ApiResponse<List<PageResponse>> listContentPages(CurrentUser user,
            @RequestParam(required = false) String query) {
        List<PageResponse> result = (query == null
                ? content.listPages(user)
                : content.listPages(query, user)).stream().map(PageResponse::from).toList();
        return ApiResponse.success(result);
    }

    @PostMapping("/pages")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createContentPage")
    @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<PageResponse> createContentPage(CurrentUser user, @Valid @RequestBody PageRequest request) {
        return ApiResponse.success(PageResponse.from(content.createPage(
                request.slug(), request.titleEn(), request.titleAr(), request.pageType(), user)));
    }

    @PatchMapping("/pages/{id}")
    @Operation(operationId = "updateContentPage")
    @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<PageResponse> updateContentPage(@PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody PageRequest request) {
        return ApiResponse.success(PageResponse.from(content.updatePage(id, request.slug(),
                request.titleEn(), request.titleAr(), request.pageType(), request.version(), user)));
    }

    @GetMapping("/pages/{id}")
    @Operation(operationId = "getContentPage")
    @PreAuthorize("hasAnyAuthority('content.manage','content.publish','content.preview')")
    public ApiResponse<PageDetailResponse> getContentPage(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(requiredWorkflow().getPage(id, user));
    }

    @PostMapping("/pages/{id}/publish")
    @Operation(operationId = "publishContentPage")
    @PreAuthorize("hasAuthority('content.publish')")
    public ApiResponse<PageResponse> publishContentPage(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(requiredWorkflow().publishPage(id, key, user));
    }

    @PostMapping("/pages/{id}/unpublish")
    @Operation(operationId = "unpublishContentPage")
    @PreAuthorize("hasAuthority('content.publish')")
    public ApiResponse<PageResponse> unpublishContentPage(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(requiredWorkflow().unpublishPage(id, key, user));
    }

    @GetMapping("/pages/{id}/blocks") @PreAuthorize("hasAnyAuthority('content.manage','content.publish','content.preview','content.read')")
    public ApiResponse<List<ContentBlockResponse>> listBlocks(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(content.listBlocks(id, user).stream().map(ContentBlockResponse::from).toList());
    }

    @GetMapping("/banners") @Operation(operationId = "listBanners")
    @PreAuthorize("hasAnyAuthority('content.manage','content.publish','content.preview','content.read')")
    public ApiResponse<List<BannerResponse>> listBanners(CurrentUser user) {
        return ApiResponse.success(content.listBanners(user).stream().map(BannerResponse::from).toList());
    }

    @GetMapping("/faqs") @Operation(operationId = "listFaqs")
    @PreAuthorize("hasAnyAuthority('content.manage','content.publish','content.preview','content.read')")
    public ApiResponse<List<FaqResponse>> listFaqs(CurrentUser user) {
        return ApiResponse.success(content.listFaqs(user).stream().map(FaqResponse::from).toList());
    }

    @GetMapping("/legal-documents") @Operation(operationId = "listLegalDocuments")
    @PreAuthorize("hasAnyAuthority('content.manage','content.publish','legal.publish','content.read')")
    public ApiResponse<List<LegalDocumentResponse>> listLegalDocuments(CurrentUser user) {
        return ApiResponse.success(content.listLegalDocuments(user).stream().map(LegalDocumentResponse::from).toList());
    }

    @PostMapping("/pages/{id}/blocks")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createContentBlock")
    @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<ContentBlockResponse> createContentBlock(@PathVariable UUID id, CurrentUser user,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody ContentBlockCreateRequest request) {
        return ApiResponse.success(requiredWorkflow().createBlock(id, request, key, user));
    }

    @PatchMapping("/blocks/{id}")
    @Operation(operationId = "updateContentBlock")
    @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<ContentBlockResponse> updateContentBlock(@PathVariable UUID id, CurrentUser user,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody ContentBlockUpdateRequest request) {
        return ApiResponse.success(requiredWorkflow().updateBlock(id, request, key, user));
    }

    @PostMapping("/pages/{id}/blocks/reorder")
    @Operation(operationId = "reorderContentBlocks")
    @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<PageDetailResponse> reorderContentBlocks(@PathVariable UUID id, CurrentUser user,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody ContentBlockReorderRequest request) {
        return ApiResponse.success(requiredWorkflow().reorder(id, request, key, user));
    }

    @PostMapping("/pages/{id}/preview")
    @Operation(operationId = "previewContentPage")
    @PreAuthorize("hasAuthority('content.preview')")
    public ApiResponse<PagePreviewResponse> previewContentPage(@PathVariable UUID id, CurrentUser user,
            @RequestHeader("Idempotency-Key") String key) {
        return ApiResponse.success(requiredWorkflow().preview(id, key, user));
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
                request.titleEn(), request.titleAr(), request.imageFileId(), request.targetUrl(),
                request.version(), user)));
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
                request.questionAr(), request.answerEn(), request.answerAr(), request.sortOrder(),
                request.version(), user)));
    }

    @PostMapping("/faqs/{id}/publish")
    @Operation(operationId = "publishFaq")
    @PreAuthorize("hasAuthority('content.publish')")
    public ApiResponse<FaqResponse> publishFaq(@PathVariable UUID id, CurrentUser user,
            @RequestHeader("Idempotency-Key") String key) {
        return ApiResponse.success(requiredWorkflow().publishFaq(id, key, user));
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
                request.version(), request.titleEn(), request.titleAr(), request.bodyEn(), request.bodyAr(),
                request.lockVersion(), user)));
    }

    @PostMapping("/legal-documents/{id}/publish")
    @Operation(operationId = "publishLegalDocument")
    @PreAuthorize("hasAuthority('legal.publish')")
    public ApiResponse<LegalDocumentResponse> publishLegalDocument(@PathVariable UUID id,
            CurrentUser user, @RequestHeader("Idempotency-Key") String key) {
        return ApiResponse.success(requiredWorkflow().publishLegal(id, key, user));
    }

    private ContentWorkflowService requiredWorkflow() {
        return Objects.requireNonNull(workflow, "content workflow is required");
    }
}
