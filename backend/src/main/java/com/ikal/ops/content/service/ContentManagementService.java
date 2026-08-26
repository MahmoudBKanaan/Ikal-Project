package com.ikal.ops.content.service;

import com.ikal.ops.content.domain.Banner;
import com.ikal.ops.content.domain.ContentBlock;
import com.ikal.ops.content.domain.ContentBlockType;
import com.ikal.ops.content.domain.FAQ;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.domain.Page;
import com.ikal.ops.content.domain.PageType;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

/** Administrative mutation boundary for SKB CMS aggregates. */
public interface ContentManagementService {
    List<Page> listPages(CurrentUser user);

    default List<Page> listPages(String query, CurrentUser user) {
        return listPages(user);
    }

    Page createPage(String slug, String titleEn, String titleAr, PageType type, CurrentUser user);

    default Page updatePage(UUID id, String slug, String titleEn, String titleAr, PageType type, CurrentUser user) {
        return updatePage(id, slug, titleEn, titleAr, type, null, user);
    }

    Page updatePage(UUID id, String slug, String titleEn, String titleAr, PageType type, Long expectedVersion,
            CurrentUser user);
    Page publishPage(UUID id, CurrentUser user);
    Page unpublishPage(UUID id, CurrentUser user);

    List<ContentBlock> listBlocks(UUID pageId, CurrentUser user);
    List<Banner> listBanners(CurrentUser user);
    List<FAQ> listFaqs(CurrentUser user);
    List<LegalDocument> listLegalDocuments(CurrentUser user);

    ContentBlock createContentBlock(UUID pageId, String key, String contentEn, String contentAr,
            ContentBlockType type, Integer sortOrder, CurrentUser user);
    default ContentBlock updateContentBlock(UUID id, String key, String contentEn, String contentAr,
            ContentBlockType type, Integer sortOrder, CurrentUser user) {
        return updateContentBlock(id, key, contentEn, contentAr, type, sortOrder, null, user);
    }

    ContentBlock updateContentBlock(UUID id, String key, String contentEn, String contentAr,
            ContentBlockType type, Integer sortOrder, Long expectedVersion, CurrentUser user);

    Banner createBanner(UUID brandId, String titleEn, String titleAr, String imageFileId,
            String targetUrl, CurrentUser user);
    default Banner updateBanner(UUID id, UUID brandId, String titleEn, String titleAr,
            String imageFileId, String targetUrl, CurrentUser user) {
        return updateBanner(id, brandId, titleEn, titleAr, imageFileId, targetUrl, null, user);
    }

    Banner updateBanner(UUID id, UUID brandId, String titleEn, String titleAr,
            String imageFileId, String targetUrl, Long expectedVersion, CurrentUser user);

    FAQ createFaq(String questionEn, String questionAr, String answerEn, String answerAr,
            Integer sortOrder, CurrentUser user);
    default FAQ updateFaq(UUID id, String questionEn, String questionAr, String answerEn, String answerAr,
            Integer sortOrder, CurrentUser user) {
        return updateFaq(id, questionEn, questionAr, answerEn, answerAr, sortOrder, null, user);
    }

    FAQ updateFaq(UUID id, String questionEn, String questionAr, String answerEn, String answerAr,
            Integer sortOrder, Long expectedVersion, CurrentUser user);

    LegalDocument createLegalDocument(LegalDocumentType type, String version, String titleEn,
            String titleAr, String bodyEn, String bodyAr, CurrentUser user);
    default LegalDocument updateLegalDocument(UUID id, String version, String titleEn, String titleAr,
            String bodyEn, String bodyAr, CurrentUser user) {
        return updateLegalDocument(id, version, titleEn, titleAr, bodyEn, bodyAr, null, user);
    }

    LegalDocument updateLegalDocument(UUID id, String version, String titleEn, String titleAr,
            String bodyEn, String bodyAr, Long expectedVersion, CurrentUser user);
}
