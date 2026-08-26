package com.ikal.ops.content.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.content.domain.Banner;
import com.ikal.ops.content.domain.BannerStatus;
import com.ikal.ops.content.domain.ContentBlock;
import com.ikal.ops.content.domain.ContentBlockStatus;
import com.ikal.ops.content.domain.ContentBlockType;
import com.ikal.ops.content.domain.FAQ;
import com.ikal.ops.content.domain.FAQStatus;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentStatus;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.domain.Page;
import com.ikal.ops.content.domain.PageStatus;
import com.ikal.ops.content.domain.PageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import java.util.List;

/** Compact request and bilingual response contracts for internal CMS management APIs. */
public final class ContentManagementDtos {
    private ContentManagementDtos() {
    }

    public record PageRequest(
            @NotBlank @Size(max = 160) String slug,
            @NotBlank @Size(max = 255) String titleEn,
            @NotBlank @Size(max = 255) String titleAr,
            @NotNull PageType pageType,
            Long version) {
    }

    public record PageResponse(UUID id, String slug, String titleEn, String titleAr,
            PageType pageType, PageStatus status,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant publishedAt,
            Long version) {
        public static PageResponse from(Page value) {
            return new PageResponse(value.getId(), value.getSlug(), value.getTitleEn(),
                    value.getTitleAr(), value.getPageType(), value.getStatus(), value.getPublishedAt(),
                    value.getVersion() == null ? 0L : value.getVersion());
        }
    }

    public record PageDetailResponse(PageResponse page, List<ContentBlockResponse> blocks) {}

    public record PagePreviewResponse(PageResponse page, List<ContentBlockResponse> blocks,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant previewedAt) {}

    public record ContentBlockCreateRequest(
            @NotBlank @Size(max = 100) String blockKey,
            @NotBlank String contentEn,
            @NotBlank String contentAr,
            @NotNull ContentBlockType type,
            @NotNull @PositiveOrZero Integer sortOrder) {}

    public record ContentBlockReorderRequest(@NotNull @Size(min = 1, max = 200) List<@NotNull UUID> blockIds) {}

    public record ContactMessageResolveRequest(@NotBlank @Size(max = 1000) String resolutionNote) {}

    public record ContentBlockRequest(
            @NotNull UUID pageId,
            @NotBlank @Size(max = 100) String blockKey,
            @NotBlank String contentEn,
            @NotBlank String contentAr,
            @NotNull ContentBlockType type,
            @NotNull @PositiveOrZero Integer sortOrder) {
    }

    public record ContentBlockUpdateRequest(
            @NotBlank @Size(max = 100) String blockKey,
            @NotBlank String contentEn,
            @NotBlank String contentAr,
            @NotNull ContentBlockType type,
            @NotNull @PositiveOrZero Integer sortOrder,
            Long version) {
    }

    public record ContentBlockResponse(UUID id, UUID pageId, String blockKey,
            String contentEn, String contentAr, ContentBlockType type, Integer sortOrder,
            ContentBlockStatus status, Long version) {
        public static ContentBlockResponse from(ContentBlock value) {
            return new ContentBlockResponse(value.getId(), value.getPageId(), value.getBlockKey(),
                    value.getContentEn(), value.getContentAr(), value.getType(), value.getSortOrder(),
                    value.getStatus(), value.getVersion() == null ? 0L : value.getVersion());
        }
    }

    public record BannerRequest(UUID brandId,
            @NotBlank @Size(max = 255) String titleEn,
            @NotBlank @Size(max = 255) String titleAr,
            @NotBlank @Size(max = 255) String imageFileId,
            @Size(max = 2048) String targetUrl,
            Long version) {
    }

    public record BannerResponse(UUID id, UUID brandId, String titleEn, String titleAr,
            String imageFileId, String targetUrl, BannerStatus status, Long version) {
        public static BannerResponse from(Banner value) {
            return new BannerResponse(value.getId(), value.getBrandId(), value.getTitleEn(),
                    value.getTitleAr(), value.getImageFileId(), value.getTargetUrl(), value.getStatus(),
                    value.getVersion() == null ? 0L : value.getVersion());
        }
    }

    public record FaqRequest(
            @NotBlank @Size(max = 1000) String questionEn,
            @NotBlank @Size(max = 1000) String questionAr,
            @NotBlank String answerEn,
            @NotBlank String answerAr,
            @NotNull @PositiveOrZero Integer sortOrder,
            Long version) {
    }

    public record FaqResponse(UUID id, String questionEn, String questionAr,
            String answerEn, String answerAr, Integer sortOrder, FAQStatus status, Long version) {
        public static FaqResponse from(FAQ value) {
            return new FaqResponse(value.getId(), value.getQuestionEn(), value.getQuestionAr(),
                    value.getAnswerEn(), value.getAnswerAr(), value.getSortOrder(), value.getStatus(),
                    value.getVersion() == null ? 0L : value.getVersion());
        }
    }

    public record LegalDocumentRequest(
            @NotNull LegalDocumentType type,
            @NotBlank @Size(max = 64) String version,
            @NotBlank @Size(max = 255) String titleEn,
            @NotBlank @Size(max = 255) String titleAr,
            @NotBlank String bodyEn,
            @NotBlank String bodyAr,
            Long lockVersion) {
    }

    public record LegalDocumentResponse(UUID id, LegalDocumentType type, String version,
            String titleEn, String titleAr, String bodyEn, String bodyAr,
            LegalDocumentStatus status,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant publishedAt,
            Long lockVersion) {
        public static LegalDocumentResponse from(LegalDocument value) {
            return new LegalDocumentResponse(value.getId(), value.getType(), value.getDocumentVersion(),
                    value.getTitleEn(), value.getTitleAr(), value.getBodyEn(), value.getBodyAr(),
                    value.getStatus(), value.getPublishedAt(),
                    value.getVersion() == null ? 0L : value.getVersion());
        }
    }
}
