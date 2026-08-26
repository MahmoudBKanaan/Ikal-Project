package com.ikal.ops.hr.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator;
import com.ikal.ops.hr.dto.EmployeeSummary;
import com.ikal.ops.hr.service.EmployeeSearchService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.time.LocalDate;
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
class EmployeeManagementControllerTest {
    @Mock private EmployeeSearchService employees;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "hr-reader",
                Set.of("hr.employee.read"),
                Set.of());
        when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(new EmployeeManagementController(employees))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void searchesPagedEmployeesByScopeStatusAndDocumentExpiryWithoutContactPii()
            throws Exception {
        UUID id = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        PaginationRequest pagination = new PaginationRequest(1, 10);
        EmployeeSummary summary = new EmployeeSummary(
                id,
                legalEntityId,
                departmentId,
                brandId,
                outletId,
                "EMP-001",
                "Ahmed Ali",
                "أحمد علي",
                LocalDate.of(2024, 1, 1),
                EmployeeStatus.ACTIVE,
                EmployeeDocumentExpiryIndicator.EXPIRED,
                LocalDate.of(2026, 8, 1));
        when(employees.search(
                        legalEntityId,
                        departmentId,
                        brandId,
                        outletId,
                        EmployeeStatus.ACTIVE,
                        EmployeeDocumentExpiryIndicator.EXPIRED,
                        "أحمد",
                        pagination,
                        actor))
                .thenReturn(PageResponse.of(List.of(summary), pagination, 21));

        mockMvc.perform(get("/api/v1/hr/employees")
                        .param("legalEntityId", legalEntityId.toString())
                        .param("departmentId", departmentId.toString())
                        .param("brandId", brandId.toString())
                        .param("outletId", outletId.toString())
                        .param("status", "ACTIVE")
                        .param("documentExpiry", "EXPIRED")
                        .param("q", "أحمد")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.data.content[0].employeeNumber").value("EMP-001"))
                .andExpect(jsonPath("$.data.content[0].departmentId")
                        .value(departmentId.toString()))
                .andExpect(jsonPath("$.data.content[0].outletId").value(outletId.toString()))
                .andExpect(jsonPath("$.data.content[0].documentExpiryIndicator")
                        .value("EXPIRED"))
                .andExpect(jsonPath("$.data.content[0].phone").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].email").doesNotExist())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(10))
                .andExpect(jsonPath("$.data.totalElements").value(21))
                .andExpect(jsonPath("$.data.hasNext").value(true))
                .andExpect(jsonPath("$.data.hasPrevious").value(true));
        verify(employees).search(
                legalEntityId,
                departmentId,
                brandId,
                outletId,
                EmployeeStatus.ACTIVE,
                EmployeeDocumentExpiryIndicator.EXPIRED,
                "أحمد",
                pagination,
                actor);
    }

    @Test
    void appliesBoundedDefaultPagination() throws Exception {
        when(employees.search(
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        PaginationRequest.defaults(),
                        actor))
                .thenReturn(PageResponse.emptyPage(PaginationRequest.defaults()));

        mockMvc.perform(get("/api/v1/hr/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20));
    }
}
