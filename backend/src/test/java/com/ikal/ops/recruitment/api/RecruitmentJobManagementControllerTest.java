package com.ikal.ops.recruitment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.domain.JobType;
import com.ikal.ops.recruitment.dto.CreateJobPostRequest;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import com.ikal.ops.recruitment.dto.UpdateJobPostRequest;
import com.ikal.ops.recruitment.service.JobPostManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class RecruitmentJobManagementControllerTest {
    @Mock private JobPostManagementService jobs;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "recruitment-manager",
                Set.of("recruitment.job.manage"), Set.of());
        when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(new RecruitmentJobManagementController(jobs))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void createsManagementJobPostWithStagedQuestionsAndReturnsBothLanguages() throws Exception {
        UUID id = UUID.randomUUID();
        when(jobs.create(any(CreateJobPostRequest.class), any(CurrentUser.class))).thenReturn(
                new JobPostManagementResponse(id, actor.ikalCompanyId(), "Operations Lead",
                        "قائد العمليات", "Lead operations", "قيادة العمليات",
                        "Five years", "خمس سنوات", JobType.FULL_TIME,
                        JobPostStatus.DRAFT, null, null));

        mockMvc.perform(post("/api/v1/recruitment/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titleEn":"Operations Lead","titleAr":"قائد العمليات",
                                 "descriptionEn":"Lead operations","descriptionAr":"قيادة العمليات",
                                 "requirementsEn":"Five years","requirementsAr":"خمس سنوات",
                                 "jobType":"FULL_TIME",
                                 "questions":[{"promptEn":"Why Ikal?","promptAr":"لماذا إكال؟",
                                   "responseType":"LONG_TEXT","required":true,"options":[],"sortOrder":0}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.ikalCompanyId").value(actor.ikalCompanyId().toString()))
                .andExpect(jsonPath("$.data.titleEn").value("Operations Lead"))
                .andExpect(jsonPath("$.data.titleAr").value("قائد العمليات"))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.publishedAt").doesNotExist())
                .andExpect(jsonPath("$.data.closedAt").doesNotExist());
        ArgumentCaptor<CreateJobPostRequest> request =
                ArgumentCaptor.forClass(CreateJobPostRequest.class);
        verify(jobs).create(request.capture(), org.mockito.ArgumentMatchers.eq(actor));
        org.assertj.core.api.Assertions.assertThat(request.getValue().questions())
                .singleElement()
                .satisfies(question -> {
                    org.assertj.core.api.Assertions.assertThat(question.promptEn())
                            .isEqualTo("Why Ikal?");
                    org.assertj.core.api.Assertions.assertThat(question.required()).isTrue();
                });
    }

    @Test
    void rejectsIncompleteBilingualJobBeforeService() throws Exception {
        mockMvc.perform(post("/api/v1/recruitment/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titleEn\":\"English only\",\"jobType\":\"FULL_TIME\"}"))
                .andExpect(status().isBadRequest());
        verify(jobs, never()).create(any(), any());
    }

    @Test
    void updatesManagementJobPostAndReturnsPreservedLifecycle() throws Exception {
        UUID id = UUID.randomUUID();
        when(jobs.update(org.mockito.ArgumentMatchers.eq(id),
                any(UpdateJobPostRequest.class), any(CurrentUser.class))).thenReturn(
                new JobPostManagementResponse(id, actor.ikalCompanyId(), "Updated title",
                        "العنوان المحدث", "Updated description", "الوصف المحدث",
                        "Updated requirements", "المتطلبات المحدثة", JobType.CONTRACT,
                        JobPostStatus.PUBLISHED, java.time.Instant.parse("2026-07-14T10:00:00Z"), null));

        mockMvc.perform(patch("/api/v1/recruitment/jobs/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titleEn":"Updated title","titleAr":"العنوان المحدث",
                                 "descriptionEn":"Updated description","descriptionAr":"الوصف المحدث",
                                 "requirementsEn":"Updated requirements","requirementsAr":"المتطلبات المحدثة",
                                 "jobType":"CONTRACT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.titleEn").value("Updated title"))
                .andExpect(jsonPath("$.data.titleAr").value("العنوان المحدث"))
                .andExpect(jsonPath("$.data.jobType").value("CONTRACT"))
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.publishedAt").value("2026-07-14T10:00:00Z"));
        verify(jobs).update(org.mockito.ArgumentMatchers.eq(id),
                any(UpdateJobPostRequest.class), org.mockito.ArgumentMatchers.eq(actor));
    }

    @Test
    void rejectsIncompleteUpdateBeforeService() throws Exception {
        UUID id = UUID.randomUUID();
        mockMvc.perform(patch("/api/v1/recruitment/jobs/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titleEn\":\"English only\",\"jobType\":\"FULL_TIME\"}"))
                .andExpect(status().isBadRequest());
        verify(jobs, never()).update(any(), any(), any());
    }
}
