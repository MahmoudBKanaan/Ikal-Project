package com.ikal.ops.recruitment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSummary;
import com.ikal.ops.recruitment.service.ManagementJobApplicationSearchService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
class RecruitmentApplicationManagementControllerTest {
    @Mock private ManagementJobApplicationSearchService applications;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "recruiter",
                Set.of("recruitment.application.read"), Set.of());
        when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new RecruitmentApplicationManagementController(applications))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void searchesApplicationsByJobAndStatusWithoutCvOrCoverLetter() throws Exception {
        UUID id = UUID.randomUUID();
        UUID jobPostId = UUID.randomUUID();
        when(applications.search(jobPostId, JobApplicationStatus.UNDER_REVIEW, actor))
                .thenReturn(List.of(new ManagementJobApplicationSummary(id, jobPostId,
                        "Applicant", "applicant@example.com", "+966500000000",
                        JobApplicationStatus.UNDER_REVIEW,
                        Instant.parse("2026-07-14T10:00:00Z"))));

        mockMvc.perform(get("/api/v1/recruitment/applications")
                        .param("jobPostId", jobPostId.toString())
                        .param("status", "UNDER_REVIEW"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(id.toString()))
                .andExpect(jsonPath("$.data[0].jobPostId").value(jobPostId.toString()))
                .andExpect(jsonPath("$.data[0].applicantName").value("Applicant"))
                .andExpect(jsonPath("$.data[0].applicantEmail").value("applicant@example.com"))
                .andExpect(jsonPath("$.data[0].status").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$.data[0].cvFileId").doesNotExist())
                .andExpect(jsonPath("$.data[0].coverLetter").doesNotExist())
                .andExpect(jsonPath("$.data[0].ikalCompanyId").doesNotExist());
        verify(applications).search(jobPostId, JobApplicationStatus.UNDER_REVIEW, actor);
    }

    @Test
    void supportsEmptyUnfilteredSearch() throws Exception {
        when(applications.search(null, null, actor)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/recruitment/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
        verify(applications).search(null, null, actor);
    }
}
