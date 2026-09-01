package com.ikal.ops.recruitment.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.common.api.UnpagedManagementList;
import com.ikal.ops.recruitment.domain.JobType;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import com.ikal.ops.recruitment.service.JobPostManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.util.List;
import java.util.Arrays;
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
class RecruitmentJobListControllerTest {
    @Mock private JobPostManagementService jobs;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "recruiter",
                Set.of("recruitment.job.manage"), Set.of());
        when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(new RecruitmentJobManagementController(jobs))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void returnsBilingualManagementJobList() throws Exception {
        var method = Arrays.stream(RecruitmentJobManagementController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals("listRecruitmentJobs"))
                .findFirst()
                .orElseThrow();
        org.assertj.core.api.Assertions.assertThat(
                method.isAnnotationPresent(UnpagedManagementList.class)).isTrue();

        UUID id = UUID.randomUUID();
        when(jobs.list(actor)).thenReturn(List.of(new JobPostManagementResponse(id,
                actor.ikalCompanyId(), "Barista", "باريستا", "Description", "الوصف",
                "Requirements", "المتطلبات", JobType.FULL_TIME, JobPostStatus.DRAFT,
                null, null)));

        mockMvc.perform(get("/api/v1/recruitment/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(id.toString()))
                .andExpect(jsonPath("$.data[0].titleEn").value("Barista"))
                .andExpect(jsonPath("$.data[0].titleAr").value("باريستا"))
                .andExpect(jsonPath("$.data[0].status").value("DRAFT"));
        verify(jobs).list(actor);
    }

    @Test
    void returnsDirectManagementJobDetail() throws Exception {
        UUID id = UUID.randomUUID();
        when(jobs.get(id, actor)).thenReturn(new JobPostManagementResponse(id,
                actor.ikalCompanyId(), "Barista", "باريستا", "Description", "الوصف",
                "Requirements", "المتطلبات", JobType.FULL_TIME, JobPostStatus.DRAFT,
                null, null));

        mockMvc.perform(get("/api/v1/recruitment/jobs/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.titleEn").value("Barista"));
        verify(jobs).get(id, actor);
    }
}
