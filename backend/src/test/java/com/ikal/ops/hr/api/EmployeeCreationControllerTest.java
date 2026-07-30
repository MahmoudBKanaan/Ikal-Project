package com.ikal.ops.hr.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.CreateEmployeeRequest;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.service.EmployeeCreationService;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class EmployeeCreationControllerTest {
    @Mock private EmployeeCreationService employees;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "hr-manager",
                Set.of("hr.employee.manage"), Set.of());
        when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(new EmployeeCreationController(employees))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void createsBilingualEmployeeWithServerOwnedCompanyAndStatus() throws Exception {
        UUID id = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(employees.create(any(CreateEmployeeRequest.class), org.mockito.Mockito.eq(actor)))
                .thenReturn(new EmployeeResponse(id, legalEntityId, brandId, "EMP-001",
                        "Ahmed Ali", "أحمد علي", "+966501234567", "ahmed@example.com",
                        LocalDate.of(2024, 1, 1), EmployeeStatus.ACTIVE));

        mockMvc.perform(post("/api/v1/hr/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"legalEntityId":"%s","brandId":"%s",
                                 "employeeNumber":"EMP-001","fullNameEn":"Ahmed Ali",
                                 "fullNameAr":"أحمد علي","phone":"+966501234567",
                                 "email":"ahmed@example.com","hireDate":"2024-01-01"}
                                """.formatted(legalEntityId, brandId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.fullNameAr").value("أحمد علي"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.ikalCompanyId").doesNotExist());
        verify(employees).create(any(CreateEmployeeRequest.class), org.mockito.Mockito.eq(actor));
    }

    @Test
    void rejectsMissingRequiredFieldsBeforeServiceInvocation() throws Exception {
        mockMvc.perform(post("/api/v1/hr/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        verify(employees, never()).create(any(), any());
    }
}
