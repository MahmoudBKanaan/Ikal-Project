package com.ikal.ops.hr.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.domain.HRRequestType;
import com.ikal.ops.hr.dto.HRRequestResponse;
import com.ikal.ops.hr.service.HRRequestListingService;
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
class HRRequestManagementControllerTest {
    @Mock private HRRequestListingService requests;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "hr-reader",
                Set.of("hr.request.read"), Set.of());
        when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(new HRRequestManagementController(requests))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void listsRequestsByEmployeeAndStatusWithSkbFields() throws Exception {
        UUID id = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-07-15T08:00:00Z");
        when(requests.list(employeeId, HRRequestStatus.PENDING, actor)).thenReturn(List.of(
                new HRRequestResponse(id, employeeId, HRRequestType.ANNUAL_LEAVE,
                        "Annual leave", "Family holiday", HRRequestStatus.PENDING,
                        null, createdAt, null)));

        mockMvc.perform(get("/api/v1/hr/requests")
                        .param("employeeId", employeeId.toString())
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(id.toString()))
                .andExpect(jsonPath("$.data[0].employeeId").value(employeeId.toString()))
                .andExpect(jsonPath("$.data[0].type").value("ANNUAL_LEAVE"))
                .andExpect(jsonPath("$.data[0].status").value("PENDING"))
                .andExpect(jsonPath("$.data[0].createdAt").value(createdAt.toString()))
                .andExpect(jsonPath("$.data[0].ikalCompanyId").doesNotExist())
                .andExpect(jsonPath("$.data[0].deletedAt").doesNotExist());
        verify(requests).list(employeeId, HRRequestStatus.PENDING, actor);
    }

    @Test
    void supportsEmptyUnfilteredListing() throws Exception {
        when(requests.list(null, null, actor)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/hr/requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
        verify(requests).list(null, null, actor);
    }
}
