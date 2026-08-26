package com.ikal.ops.recruitment.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.recruitment.domain.ApplicationCvScanState;
import com.ikal.ops.recruitment.domain.InterviewStatus;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSearchCriteria;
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
import org.mockito.ArgumentCaptor;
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
    actor =
        new CurrentUser(
            UUID.randomUUID(),
            UUID.randomUUID(),
            "recruiter",
            Set.of("recruitment.application.read"),
            Set.of());
    when(userResolver.currentUser()).thenReturn(actor);
    mockMvc =
        MockMvcBuilders.standaloneSetup(
                new RecruitmentApplicationManagementController(applications))
            .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
            .build();
  }

  @Test
  void searchesMaskedPagedApplicationsWithJobStatusCvAndInterviewFilters() throws Exception {
    UUID id = UUID.randomUUID();
    UUID jobPostId = UUID.randomUUID();
    ManagementJobApplicationSummary row =
        new ManagementJobApplicationSummary(
            id,
            jobPostId,
            "Applicant",
            "a***@example.com",
            "********0000",
            JobApplicationStatus.UNDER_REVIEW,
            Instant.parse("2026-07-14T10:00:00Z"),
            true,
            ApplicationCvScanState.CLEAN,
            InterviewStatus.SCHEDULED);
    when(applications.search(any(), any(), any(), any(), eq(actor)))
        .thenReturn(PageResponse.of(List.of(row), PaginationRequest.of(0, 20), 1));

    mockMvc
        .perform(
            get("/api/v1/recruitment/applications")
                .param("jobPostId", jobPostId.toString())
                .param("status", "UNDER_REVIEW")
                .param("hasCv", "true")
                .param("cvScanStatus", "CLEAN")
                .param("hasInterview", "true")
                .param("interviewStatus", "SCHEDULED")
                .param("page", "0")
                .param("size", "20")
                .param("sortBy", "submittedAt")
                .param("sortDirection", "DESC"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.content[0].id").value(id.toString()))
        .andExpect(jsonPath("$.data.content[0].jobPostId").value(jobPostId.toString()))
        .andExpect(jsonPath("$.data.content[0].applicantName").value("Applicant"))
        .andExpect(jsonPath("$.data.content[0].maskedEmail").value("a***@example.com"))
        .andExpect(jsonPath("$.data.content[0].cvPresent").value(true))
        .andExpect(jsonPath("$.data.content[0].cvScanStatus").value("CLEAN"))
        .andExpect(jsonPath("$.data.content[0].interviewStatus").value("SCHEDULED"))
        .andExpect(jsonPath("$.data.content[0].cvFileId").doesNotExist())
        .andExpect(jsonPath("$.data.content[0].coverLetter").doesNotExist())
        .andExpect(jsonPath("$.data.content[0].applicantEmail").doesNotExist())
        .andExpect(jsonPath("$.data.page").value(0))
        .andExpect(jsonPath("$.data.size").value(20))
        .andExpect(jsonPath("$.data.totalElements").value(1));

    ArgumentCaptor<ManagementJobApplicationSearchCriteria> criteria =
        ArgumentCaptor.forClass(ManagementJobApplicationSearchCriteria.class);
    verify(applications)
        .search(criteria.capture(), any(), eq("submittedAt"), eq("DESC"), eq(actor));
    assertThat(criteria.getValue())
        .isEqualTo(
            new ManagementJobApplicationSearchCriteria(
                jobPostId,
                JobApplicationStatus.UNDER_REVIEW,
                true,
                ApplicationCvScanState.CLEAN,
                true,
                InterviewStatus.SCHEDULED));
  }

  @Test
  void supportsEmptyUnfilteredPagedSearch() throws Exception {
    when(applications.search(any(), any(), isNull(), isNull(), eq(actor)))
        .thenReturn(PageResponse.emptyPage());

    mockMvc
        .perform(get("/api/v1/recruitment/applications"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.content").isArray())
        .andExpect(jsonPath("$.data.content").isEmpty())
        .andExpect(jsonPath("$.data.totalElements").value(0));
    verify(applications).search(any(), any(), isNull(), isNull(), eq(actor));
  }
}
