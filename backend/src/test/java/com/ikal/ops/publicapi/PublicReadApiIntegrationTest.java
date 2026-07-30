package com.ikal.ops.publicapi;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.common.ratelimit.PublicApiRateLimitInterceptor;
import com.ikal.ops.common.ratelimit.RateLimitPolicy;
import com.ikal.ops.common.ratelimit.RateLimiter;
import com.ikal.ops.content.api.PublicContentController;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.dto.PublicLegalDocumentResponse;
import com.ikal.ops.content.service.PublicLegalDocumentQueryService;
import com.ikal.ops.content.service.PublicPageQueryService;
import com.ikal.ops.menu.api.PublicMenuController;
import com.ikal.ops.menu.dto.PublicBrandResponse;
import com.ikal.ops.menu.service.MenuPublicQueryService;
import com.ikal.ops.recruitment.api.PublicJobController;
import com.ikal.ops.recruitment.domain.JobType;
import com.ikal.ops.recruitment.dto.PublicJobResponse;
import com.ikal.ops.recruitment.service.PublicJobQueryService;
import java.time.Duration;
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
class PublicReadApiIntegrationTest {
    @Mock private MenuPublicQueryService menus;
    @Mock private PublicPageQueryService pages;
    @Mock private PublicLegalDocumentQueryService legalDocuments;
    @Mock private PublicJobQueryService jobs;
    @Mock private RateLimiter rateLimiter;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        PublicApiRateLimitInterceptor rateLimit = new PublicApiRateLimitInterceptor(
                rateLimiter, 300, Duration.ofMinutes(1));
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new PublicMenuController(menus),
                        new PublicContentController(pages, legalDocuments),
                        new PublicJobController(jobs))
                .addInterceptors(rateLimit)
                .build();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.clear();
    }

    @Test
    void routesAnonymousPublicBrandLegalDocumentAndJobReadsThroughSharedBoundary()
            throws Exception {
        when(menus.listBrands("en")).thenReturn(List.of(new PublicBrandResponse(
                "LUQMA", "Luqma", "\u0644\u0642\u0645\u0629", "Luqma", BrandType.CLOUD, null,
                "Premium", "\u0641\u0627\u062e\u0631", "Premium")));
        when(legalDocuments.getByType("PRIVACY_POLICY", "en")).thenReturn(
                new PublicLegalDocumentResponse(LegalDocumentType.PRIVACY_POLICY, "2.0",
                        "Privacy policy", "English policy",
                        Instant.parse("2026-07-14T12:00:00Z")));
        UUID jobId = UUID.randomUUID();
        when(jobs.listPublished("en")).thenReturn(List.of(new PublicJobResponse(
                jobId, "Barista", "Prepare beverages", "Customer service",
                JobType.FULL_TIME, Instant.parse("2026-07-14T12:00:00Z"))));

        mockMvc.perform(get("/api/v1/public/brands").with(request -> {
                    request.setRemoteAddr("203.0.113.10");
                    return request;
                }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].brandCode").value("LUQMA"));
        mockMvc.perform(get("/api/v1/public/legal-documents/PRIVACY_POLICY")
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.10");
                            return request;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Privacy policy"));
        mockMvc.perform(get("/api/v1/public/jobs").with(request -> {
                    request.setRemoteAddr("203.0.113.10");
                    return request;
                }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("Barista"))
                .andExpect(jsonPath("$.meta.locale").value("en"));

        verify(rateLimiter, org.mockito.Mockito.times(3)).consume(
                eq("public-api.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
    }

    @Test
    void propagatesArabicLocaleAndRtlMetadataAcrossPublicApis() throws Exception {
        RequestContextHolder.set(RequestContext.anonymous(
                UUID.randomUUID(), "ar-SA", "203.0.113.20", "integration-test"));
        when(menus.listBrands("ar-sa")).thenReturn(List.of(new PublicBrandResponse(
                "LUQMA", "Luqma", "\u0644\u0642\u0645\u0629", "\u0644\u0642\u0645\u0629", BrandType.CLOUD, null,
                "Premium", "\u0641\u0627\u062e\u0631", "\u0641\u0627\u062e\u0631")));
        when(legalDocuments.getByType("PRIVACY_POLICY", "ar-sa")).thenReturn(
                new PublicLegalDocumentResponse(LegalDocumentType.PRIVACY_POLICY, "2.0",
                        "\u0633\u064a\u0627\u0633\u0629 \u0627\u0644\u062e\u0635\u0648\u0635\u064a\u0629",
                        "\u0646\u0635 \u0627\u0644\u0633\u064a\u0627\u0633\u0629",
                        Instant.parse("2026-07-14T12:00:00Z")));
        when(jobs.listPublished("ar-sa")).thenReturn(List.of(new PublicJobResponse(
                UUID.randomUUID(), "\u0628\u0627\u0631\u064a\u0633\u062a\u0627",
                "\u0648\u0635\u0641 \u0627\u0644\u0648\u0638\u064a\u0641\u0629",
                "\u0645\u062a\u0637\u0644\u0628\u0627\u062a \u0627\u0644\u0648\u0638\u064a\u0641\u0629",
                JobType.FULL_TIME, Instant.parse("2026-07-14T12:00:00Z"))));

        mockMvc.perform(get("/api/v1/public/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].displayName").value("\u0644\u0642\u0645\u0629"))
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
        mockMvc.perform(get("/api/v1/public/legal-documents/PRIVACY_POLICY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("\u0633\u064a\u0627\u0633\u0629 \u0627\u0644\u062e\u0635\u0648\u0635\u064a\u0629"))
                .andExpect(jsonPath("$.data.body").value("\u0646\u0635 \u0627\u0644\u0633\u064a\u0627\u0633\u0629"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
        mockMvc.perform(get("/api/v1/public/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("\u0628\u0627\u0631\u064a\u0633\u062a\u0627"))
                .andExpect(jsonPath("$.data[0].description").value("\u0648\u0635\u0641 \u0627\u0644\u0648\u0638\u064a\u0641\u0629"))
                .andExpect(jsonPath("$.data[0].requirements").value("\u0645\u062a\u0637\u0644\u0628\u0627\u062a \u0627\u0644\u0648\u0638\u064a\u0641\u0629"))
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));

        verify(menus).listBrands("ar-sa");
        verify(legalDocuments).getByType("PRIVACY_POLICY", "ar-sa");
        verify(jobs).listPublished("ar-sa");
    }

    @Test
    void propagatesRegionalEnglishLocaleAndLtrMetadataAcrossPublicApis() throws Exception {
        RequestContextHolder.set(RequestContext.anonymous(
                UUID.randomUUID(), "en-GB", "203.0.113.30", "integration-test"));
        when(menus.listBrands("en-gb")).thenReturn(List.of(new PublicBrandResponse(
                "LUQMA", "Luqma", "\u0644\u0642\u0645\u0629", "Luqma", BrandType.CLOUD, null,
                "Premium pastries", "\u0645\u0639\u062c\u0646\u0627\u062a \u0641\u0627\u062e\u0631\u0629", "Premium pastries")));
        when(legalDocuments.getByType("PRIVACY_POLICY", "en-gb")).thenReturn(
                new PublicLegalDocumentResponse(LegalDocumentType.PRIVACY_POLICY, "2.0",
                        "Privacy policy", "English policy text",
                        Instant.parse("2026-07-14T12:00:00Z")));
        when(jobs.listPublished("en-gb")).thenReturn(List.of(new PublicJobResponse(
                UUID.randomUUID(), "Barista", "Prepare beverages", "Customer service",
                JobType.FULL_TIME, Instant.parse("2026-07-14T12:00:00Z"))));

        mockMvc.perform(get("/api/v1/public/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].displayName").value("Luqma"))
                .andExpect(jsonPath("$.data[0].displayDescription").value("Premium pastries"))
                .andExpect(jsonPath("$.meta.locale").value("en-gb"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
        mockMvc.perform(get("/api/v1/public/legal-documents/PRIVACY_POLICY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Privacy policy"))
                .andExpect(jsonPath("$.data.body").value("English policy text"))
                .andExpect(jsonPath("$.meta.locale").value("en-gb"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
        mockMvc.perform(get("/api/v1/public/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("Barista"))
                .andExpect(jsonPath("$.data[0].description").value("Prepare beverages"))
                .andExpect(jsonPath("$.data[0].requirements").value("Customer service"))
                .andExpect(jsonPath("$.meta.locale").value("en-gb"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));

        verify(menus).listBrands("en-gb");
        verify(legalDocuments).getByType("PRIVACY_POLICY", "en-gb");
        verify(jobs).listPublished("en-gb");
    }
}
