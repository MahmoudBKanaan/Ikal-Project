package com.ikal.ops.hr.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.dto.UpdateEmployeeRequest;
import com.ikal.ops.hr.service.EmployeeUpdateService;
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
class EmployeeUpdateControllerTest {
    @Mock private EmployeeUpdateService employees;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "hr-sensitive-manager",
                Set.of("hr.employee.sensitive.update"), Set.of());
        when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(new EmployeeUpdateController(employees))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void updatesMutableBilingualEmployeeFieldsWithoutClientOwnedIdentityOrStatus() throws Exception {
        UUID id = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(employees.update(org.mockito.Mockito.eq(id), any(UpdateEmployeeRequest.class),
                org.mockito.Mockito.eq(actor))).thenReturn(new EmployeeResponse(id, legalEntityId,
                        brandId, "EMP-001", "Updated Name", "الاسم المحدث", "+966509999999",
                        "updated@example.com", LocalDate.of(2024, 1, 1), EmployeeStatus.ACTIVE));

        mockMvc.perform(patch("/api/v1/hr/employees/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"legalEntityId":"%s","brandId":"%s",
                                 "fullNameEn":"Updated Name","fullNameAr":"الاسم المحدث",
                                 "phone":"+966509999999","email":"updated@example.com",
                                 "hireDate":"2024-01-01"}
                                """.formatted(legalEntityId, brandId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.employeeNumber").value("EMP-001"))
                .andExpect(jsonPath("$.data.fullNameAr").value("الاسم المحدث"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.ikalCompanyId").doesNotExist());
        verify(employees).update(org.mockito.Mockito.eq(id), any(UpdateEmployeeRequest.class),
                org.mockito.Mockito.eq(actor));
    }

    @Test
    void rejectsInvalidUpdateBeforeSensitiveServiceInvocation() throws Exception {
        mockMvc.perform(patch("/api/v1/hr/employees/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        verify(employees, never()).update(any(), any(), any());
    }
}
