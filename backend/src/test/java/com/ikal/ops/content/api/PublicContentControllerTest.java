package com.ikal.ops.content.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.content.domain.ContentBlockType;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.domain.PageType;
import com.ikal.ops.content.dto.PublicContentBlockResponse;
import com.ikal.ops.content.dto.PublicLegalDocumentResponse;
import com.ikal.ops.content.dto.PublicPageResponse;
import com.ikal.ops.content.service.PublicLegalDocumentQueryService;
import com.ikal.ops.content.service.PublicPageQueryService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class PublicContentControllerTest {
    @Mock private PublicPageQueryService pages;
    @Mock private PublicLegalDocumentQueryService legalDocuments;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        RequestContextHolder.clear();
        mockMvc = MockMvcBuilders
                .standaloneSetup(new PublicContentController(pages, legalDocuments))
                .build();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.clear();
    }

    @Test
    void exposesLocalizedPublicPageBySlugWithoutManagementFields() throws Exception {
        when(pages.getBySlug("about-us", "en")).thenReturn(page("About us", "<p>Welcome</p>"));

        mockMvc.perform(get("/api/v1/public/pages/{slug}", "about-us"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.slug").value("about-us"))
                .andExpect(jsonPath("$.data.title").value("About us"))
                .andExpect(jsonPath("$.data.contentBlocks[0].content").value("<p>Welcome</p>"))
                .andExpect(jsonPath("$.data.titleEn").doesNotExist())
                .andExpect(jsonPath("$.data.titleAr").doesNotExist())
                .andExpect(jsonPath("$.data.contentBlocks[0].contentEn").doesNotExist())
                .andExpect(jsonPath("$.data.contentBlocks[0].contentAr").doesNotExist())
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
        verify(pages).getBySlug("about-us", "en");
    }

    @Test
    void exposesPublishedLegalDocumentCatalogWithoutInternalStatus() throws Exception {
        when(legalDocuments.listPublished("en"))
                .thenReturn(java.util.List.of(legalDocument("Privacy policy", "<p>English policy</p>")));

        mockMvc.perform(get("/api/v1/public/legal-documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].type").value("PRIVACY_POLICY"))
                .andExpect(jsonPath("$.data[0].title").value("Privacy policy"))
                .andExpect(jsonPath("$.data[0].status").doesNotExist())
                .andExpect(jsonPath("$.data[0].titleEn").doesNotExist());
        verify(legalDocuments).listPublished("en");
    }

    @Test
    void exposesCurrentLocalizedLegalDocumentByTypeWithoutInternalStatus() throws Exception {
        when(legalDocuments.getByType("PRIVACY_POLICY", "en"))
                .thenReturn(legalDocument("Privacy policy", "<p>English policy</p>"));

        mockMvc.perform(get(
                        "/api/v1/public/legal-documents/{type}", "PRIVACY_POLICY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("PRIVACY_POLICY"))
                .andExpect(jsonPath("$.data.version").value("2.0"))
                .andExpect(jsonPath("$.data.title").value("Privacy policy"))
                .andExpect(jsonPath("$.data.body").value("<p>English policy</p>"))
                .andExpect(jsonPath("$.data.status").doesNotExist())
                .andExpect(jsonPath("$.data.titleEn").doesNotExist())
                .andExpect(jsonPath("$.data.titleAr").doesNotExist())
                .andExpect(jsonPath("$.data.bodyEn").doesNotExist())
                .andExpect(jsonPath("$.data.bodyAr").doesNotExist())
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
        verify(legalDocuments).getByType("PRIVACY_POLICY", "en");
    }

    @Test
    void supportsRegionalEnglishLocaleWithLtrMetadata() throws Exception {
        RequestContextHolder.set(RequestContext.anonymous(UUID.randomUUID(), "en-GB"));
        when(pages.getBySlug("about-us", "en-gb"))
                .thenReturn(page("About us", "<p>Welcome</p>"));
        when(legalDocuments.getByType("PRIVACY_POLICY", "en-gb"))
                .thenReturn(legalDocument("Privacy policy", "<p>English policy</p>"));

        mockMvc.perform(get("/api/v1/public/pages/{slug}", "about-us"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("About us"))
                .andExpect(jsonPath("$.data.contentBlocks[0].content").value("<p>Welcome</p>"))
                .andExpect(jsonPath("$.meta.locale").value("en-gb"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
        mockMvc.perform(get(
                        "/api/v1/public/legal-documents/{type}", "PRIVACY_POLICY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Privacy policy"))
                .andExpect(jsonPath("$.data.body").value("<p>English policy</p>"))
                .andExpect(jsonPath("$.meta.locale").value("en-gb"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
        verify(pages).getBySlug("about-us", "en-gb");
        verify(legalDocuments).getByType("PRIVACY_POLICY", "en-gb");
    }

    @Test
    void forwardsResolvedArabicLocaleAcrossBothPublicContentRoutes() throws Exception {
        RequestContextHolder.set(RequestContext.anonymous(UUID.randomUUID(), "ar-SA"));
        when(pages.getBySlug("about-us", "ar-sa"))
                .thenReturn(page("من نحن", "<p>مرحبا</p>"));
        when(legalDocuments.getByType("PRIVACY_POLICY", "ar-sa"))
                .thenReturn(legalDocument("سياسة الخصوصية", "<p>سياسة عربية</p>"));

        mockMvc.perform(get("/api/v1/public/pages/{slug}", "about-us"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("من نحن"))
                .andExpect(jsonPath("$.data.contentBlocks[0].content").value("<p>مرحبا</p>"))
                .andExpect(jsonPath("$.data.titleEn").doesNotExist())
                .andExpect(jsonPath("$.data.titleAr").doesNotExist())
                .andExpect(jsonPath("$.data.contentBlocks[0].contentEn").doesNotExist())
                .andExpect(jsonPath("$.data.contentBlocks[0].contentAr").doesNotExist())
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
        mockMvc.perform(get(
                        "/api/v1/public/legal-documents/{type}", "PRIVACY_POLICY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("سياسة الخصوصية"))
                .andExpect(jsonPath("$.data.body").value("<p>سياسة عربية</p>"))
                .andExpect(jsonPath("$.data.titleEn").doesNotExist())
                .andExpect(jsonPath("$.data.titleAr").doesNotExist())
                .andExpect(jsonPath("$.data.bodyEn").doesNotExist())
                .andExpect(jsonPath("$.data.bodyAr").doesNotExist())
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));

        verify(pages).getBySlug("about-us", "ar-sa");
        verify(legalDocuments).getByType("PRIVACY_POLICY", "ar-sa");
    }

    private static PublicPageResponse page(String title, String content) {
        return new PublicPageResponse("about-us", title, PageType.ABOUT,
                Instant.parse("2026-07-14T12:00:00Z"),
                List.of(new PublicContentBlockResponse("introduction",
                        content, ContentBlockType.RICH_TEXT, 0)));
    }

    private static PublicLegalDocumentResponse legalDocument(String title, String body) {
        return new PublicLegalDocumentResponse(
                LegalDocumentType.PRIVACY_POLICY, "2.0", title, body,
                Instant.parse("2026-07-14T12:00:00Z"));
    }
}
