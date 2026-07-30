package com.ikal.ops.hr.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.service.EmployeeDetailService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.time.LocalDate;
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
class EmployeeDetailControllerTest {
    @Mock private EmployeeDetailService employees;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "hr-sensitive-reader",
                Set.of("hr.employee.sensitive.read"), Set.of());
        when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(new EmployeeDetailController(employees))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void returnsPermissionedBilingualEmployeeDetailWithoutPersistenceInternals() throws Exception {
        UUID id = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(employees.get(id, actor)).thenReturn(new EmployeeResponse(id, legalEntityId, brandId,
                "EMP-001", "Ahmed Ali", "أحمد علي", "+966501234567",
                "ahmed@example.com", LocalDate.of(2024, 1, 1), EmployeeStatus.ACTIVE));

        mockMvc.perform(get("/api/v1/hr/employees/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.fullNameAr").value("أحمد علي"))
                .andExpect(jsonPath("$.data.phone").value("+966501234567"))
                .andExpect(jsonPath("$.data.email").value("ahmed@example.com"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.ikalCompanyId").doesNotExist())
                .andExpect(jsonPath("$.data.deletedAt").doesNotExist())
                .andExpect(jsonPath("$.data.version").doesNotExist());
        verify(employees).get(id, actor);
    }
}
