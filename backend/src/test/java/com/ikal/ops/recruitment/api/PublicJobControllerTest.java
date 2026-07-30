package com.ikal.ops.recruitment.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.recruitment.domain.JobType;
import com.ikal.ops.recruitment.dto.PublicJobResponse;
import com.ikal.ops.recruitment.service.PublicJobQueryService;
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
class PublicJobControllerTest {
    @Mock private PublicJobQueryService jobs;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        RequestContextHolder.clear();
        mockMvc = MockMvcBuilders.standaloneSetup(new PublicJobController(jobs)).build();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.clear();
    }

    @Test
    void exposesLocalizedPublicJobListWithDefaultEnglishMetadata() throws Exception {
        when(jobs.listPublished("en")).thenReturn(List.of(job("Barista")));

        mockMvc.perform(get("/api/v1/public/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].title").value("Barista"))
                .andExpect(jsonPath("$.data[0].description").value("Description"))
                .andExpect(jsonPath("$.data[0].requirements").value("Requirements"))
                .andExpect(jsonPath("$.data[0].jobType").value("FULL_TIME"))
                .andExpect(jsonPath("$.data[0].status").doesNotExist())
                .andExpect(jsonPath("$.data[0].ikalCompanyId").doesNotExist())
                .andExpect(jsonPath("$.data[0].titleEn").doesNotExist())
                .andExpect(jsonPath("$.data[0].titleAr").doesNotExist())
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
        verify(jobs).listPublished("en");
    }

    @Test
    void forwardsArabicLocaleAndReturnsRtlMetadata() throws Exception {
        RequestContextHolder.set(RequestContext.anonymous(UUID.randomUUID(), "ar-SA"));
        when(jobs.listPublished("ar-sa")).thenReturn(List.of(job("باريستا")));

        mockMvc.perform(get("/api/v1/public/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("باريستا"))
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
        verify(jobs).listPublished("ar-sa");
    }

    @Test
    void acceptsArabicJobSearchQueryWithoutEncodingLoss() throws Exception {
        RequestContextHolder.set(RequestContext.anonymous(UUID.randomUUID(), "ar-SA"));
        String query = "مُدير الـعَمَليات";
        when(jobs.searchPublished(query, "ar-sa")).thenReturn(List.of(job(query)));

        mockMvc.perform(get("/api/v1/public/jobs")
                        .param("query", query)
                        .characterEncoding("UTF-8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value(query))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));

        verify(jobs).searchPublished(query, "ar-sa");
    }

    @Test
    void returnsSuccessfulEmptyArrayWhenNoJobsArePublished() throws Exception {
        when(jobs.listPublished("en")).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/public/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void exposesArabicTitleDescriptionAndRequirementsForRegionalLocale() throws Exception {
        RequestContextHolder.set(RequestContext.anonymous(UUID.randomUUID(), "ar-SA"));
        PublicJobResponse arabic = new PublicJobResponse(
                UUID.randomUUID(),
                "\u0628\u0627\u0631\u064a\u0633\u062a\u0627",
                "\u0648\u0635\u0641 \u0627\u0644\u0648\u0638\u064a\u0641\u0629",
                "\u0645\u062a\u0637\u0644\u0628\u0627\u062a \u0627\u0644\u0648\u0638\u064a\u0641\u0629",
                JobType.FULL_TIME,
                Instant.parse("2026-07-14T12:00:00Z"));
        when(jobs.listPublished("ar-sa")).thenReturn(List.of(arabic));

        mockMvc.perform(get("/api/v1/public/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("\u0628\u0627\u0631\u064a\u0633\u062a\u0627"))
                .andExpect(jsonPath("$.data[0].description").value("\u0648\u0635\u0641 \u0627\u0644\u0648\u0638\u064a\u0641\u0629"))
                .andExpect(jsonPath("$.data[0].requirements").value("\u0645\u062a\u0637\u0644\u0628\u0627\u062a \u0627\u0644\u0648\u0638\u064a\u0641\u0629"))
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
        verify(jobs).listPublished("ar-sa");
    }

    @Test
    void exposesLocalizedPublicJobDetailsWithoutManagementFields() throws Exception {
        UUID id = UUID.randomUUID();
        RequestContextHolder.set(RequestContext.anonymous(UUID.randomUUID(), "ar-SA"));
        when(jobs.getPublished(id, "ar-sa")).thenReturn(job("باريستا"));

        mockMvc.perform(get("/api/v1/public/jobs/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("باريستا"))
                .andExpect(jsonPath("$.data.description").value("Description"))
                .andExpect(jsonPath("$.data.requirements").value("Requirements"))
                .andExpect(jsonPath("$.data.jobType").value("FULL_TIME"))
                .andExpect(jsonPath("$.data.status").doesNotExist())
                .andExpect(jsonPath("$.data.ikalCompanyId").doesNotExist())
                .andExpect(jsonPath("$.data.titleEn").doesNotExist())
                .andExpect(jsonPath("$.data.titleAr").doesNotExist())
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
        verify(jobs).getPublished(id, "ar-sa");
    }

    private static PublicJobResponse job(String title) {
        return new PublicJobResponse(UUID.randomUUID(), title, "Description", "Requirements",
                JobType.FULL_TIME, Instant.parse("2026-07-14T12:00:00Z"));
    }
}
