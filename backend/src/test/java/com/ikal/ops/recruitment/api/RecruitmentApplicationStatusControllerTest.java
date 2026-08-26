package com.ikal.ops.recruitment.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.JobApplicationStatusChangeResult;
import com.ikal.ops.recruitment.service.JobApplicationStatusChangeService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class RecruitmentApplicationStatusControllerTest {
    @Mock private JobApplicationStatusChangeService applications;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "recruiter",
                Set.of("recruitment.application.manage"), Set.of());
        when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new RecruitmentApplicationStatusController(applications))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void changesApplicationStatusUsingAuthenticatedActorAndRequestedLocale() throws Exception {
        UUID id = UUID.randomUUID();
        Instant changedAt = Instant.parse("2026-07-14T15:00:00Z");
        when(applications.change(id, JobApplicationStatus.UNDER_REVIEW, "ar-SA", actor))
                .thenReturn(new JobApplicationStatusChangeResult(
                        id, JobApplicationStatus.UNDER_REVIEW, changedAt));

        mockMvc.perform(post("/api/v1/recruitment/applications/{id}/status", id)
                        .header("Accept-Language", "ar-SA")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNDER_REVIEW\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applicationId").value(id.toString()))
                .andExpect(jsonPath("$.data.status").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$.data.changedAt").value(changedAt.toString()));
        verify(applications).change(id, JobApplicationStatus.UNDER_REVIEW, "ar-SA", actor);
    }

    @Test
    void rejectsMissingOrUnknownStatusBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/recruitment/applications/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/recruitment/applications/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"HIRED\"}"))
                .andExpect(status().isBadRequest());
    }
}
