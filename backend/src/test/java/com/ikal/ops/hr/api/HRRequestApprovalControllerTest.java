package com.ikal.ops.hr.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.domain.HRRequestType;
import com.ikal.ops.hr.dto.HRRequestResponse;
import com.ikal.ops.hr.service.HRRequestApprovalService;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class HRRequestApprovalControllerTest {
    @Mock private HRRequestApprovalService requests;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "hr-manager",
                Set.of("hr.request.manage"), Set.of());
        when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(new HRRequestApprovalController(requests))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void approvesRequestUsingAuthenticatedReviewerAndServerTimestamp() throws Exception {
        UUID id = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-07-15T08:00:00Z");
        Instant reviewedAt = Instant.parse("2026-07-15T09:00:00Z");
        when(requests.approve(id, "Approved", actor)).thenReturn(new HRRequestResponse(id, employeeId,
                HRRequestType.ANNUAL_LEAVE, "Annual leave", "Family holiday",
                HRRequestStatus.APPROVED, actor.userId(), createdAt, reviewedAt));

        mockMvc.perform(post("/api/v1/hr/requests/{id}/approve", id)
                        .contentType("application/json")
                        .content("{\"reason\":\"Approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.reviewedBy").value(actor.userId().toString()))
                .andExpect(jsonPath("$.data.reviewedAt").value(reviewedAt.toString()))
                .andExpect(jsonPath("$.data.ikalCompanyId").doesNotExist());
        verify(requests).approve(id, "Approved", actor);
    }
}
