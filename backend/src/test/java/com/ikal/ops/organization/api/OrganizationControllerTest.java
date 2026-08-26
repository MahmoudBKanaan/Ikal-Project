package com.ikal.ops.organization.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.organization.service.OrganizationAuditService;
import com.ikal.ops.organization.domain.CompanyStatus;
import com.ikal.ops.organization.dto.CompanyResponse;
import com.ikal.ops.organization.dto.CostCenterResponse;
import com.ikal.ops.organization.dto.CreateCostCenterRequest;
import com.ikal.ops.organization.dto.CreateDepartmentRequest;
import com.ikal.ops.organization.dto.DepartmentResponse;
import com.ikal.ops.organization.dto.UpdateCompanyRequest;
import com.ikal.ops.organization.dto.UpdateCostCenterRequest;
import com.ikal.ops.organization.dto.UpdateDepartmentRequest;
import com.ikal.ops.organization.service.CompanyReadService;
import com.ikal.ops.organization.service.CompanyUpdateService;
import com.ikal.ops.organization.service.OrganizationService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class OrganizationControllerTest {

    @Mock
    private OrganizationService organizationService;

    @Mock
    private CompanyReadService companyReadService;

    @Mock
    private CompanyUpdateService companyUpdateService;

    @Mock
    private OrganizationAuditService auditService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new OrganizationController(
                        organizationService, companyReadService, companyUpdateService, auditService))
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void getsIkalCompanyThroughProductionReadBoundary() throws Exception {
        UUID companyId = UUID.randomUUID();
        when(companyReadService.getCompany()).thenReturn(company(companyId));

        mockMvc.perform(get("/api/v1/ikal/company"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(companyId.toString()))
                .andExpect(jsonPath("$.data.code").value("IKAL"))
                .andExpect(jsonPath("$.data.defaultCurrency").value("SAR"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(companyReadService).getCompany();
        verify(auditService).recordSensitiveRead("ikal_company", companyId);
    }

    @Test
    void updatesIkalCompanyThroughOrganizationService() throws Exception {
        UUID companyId = UUID.randomUUID();
        UpdateCompanyRequest request = new UpdateCompanyRequest("Ikal", "Ikal", "Asia/Riyadh", "SAR");
        when(companyUpdateService.updateCompany(any(UpdateCompanyRequest.class))).thenReturn(company(companyId));

        mockMvc.perform(patch("/api/v1/ikal/company")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(companyId.toString()));

        verify(companyUpdateService).updateCompany(request);
    }

    @Test
    void listsAndCreatesDepartmentsThroughOrganizationService() throws Exception {
        UUID departmentId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        DepartmentResponse department = department(departmentId, companyId, legalEntityId, brandId);
        CreateDepartmentRequest request = new CreateDepartmentRequest(
                companyId, legalEntityId, brandId, null, "ops", "Operations", "Operations AR");
        when(organizationService.getDepartments()).thenReturn(List.of(department));
        when(organizationService.createDepartment(any(CreateDepartmentRequest.class))).thenReturn(department);

        mockMvc.perform(get("/api/v1/organization/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(departmentId.toString()))
                .andExpect(jsonPath("$.data[0].legalEntityId").value(legalEntityId.toString()))
                .andExpect(jsonPath("$.data[0].brandId").value(brandId.toString()))
                .andExpect(jsonPath("$.data[0].code").value("ops"));

        mockMvc.perform(post("/api/v1/organization/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(departmentId.toString()));

        verify(organizationService).getDepartments();
        verify(organizationService).createDepartment(request);
        verify(auditService).recordSensitiveWrite("department", departmentId);
    }

    @Test
    void updatesDepartmentThroughOrganizationService() throws Exception {
        UUID departmentId = UUID.randomUUID();
        UpdateDepartmentRequest request = new UpdateDepartmentRequest(null, "Operations", "Operations AR", "ACTIVE");
        when(organizationService.updateDepartment(eq(departmentId), any(UpdateDepartmentRequest.class)))
                .thenReturn(department(departmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()));

        mockMvc.perform(patch("/api/v1/organization/departments/{id}", departmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(departmentId.toString()));

        verify(organizationService).updateDepartment(departmentId, request);
        verify(auditService).recordSensitiveWrite("department", departmentId);
    }

    @Test
    void listsAndCreatesCostCentersThroughOrganizationService() throws Exception {
        UUID costCenterId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CostCenterResponse costCenter = costCenter(costCenterId, legalEntityId, brandId);
        CreateCostCenterRequest request = new CreateCostCenterRequest(legalEntityId, brandId, "OPS", "Operations", "Operations AR");
        when(organizationService.getCostCenters()).thenReturn(List.of(costCenter));
        when(organizationService.createCostCenter(any(CreateCostCenterRequest.class))).thenReturn(costCenter);

        mockMvc.perform(get("/api/v1/organization/cost-centres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(costCenterId.toString()))
                .andExpect(jsonPath("$.data[0].code").value("ops"));

        mockMvc.perform(post("/api/v1/organization/cost-centres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(costCenterId.toString()));

        verify(organizationService).getCostCenters();
        verify(organizationService).createCostCenter(request);
        verify(auditService).recordSensitiveWrite("cost_center", costCenterId);
    }

    @Test
    void updatesCostCenterThroughOrganizationService() throws Exception {
        UUID costCenterId = UUID.randomUUID();
        UpdateCostCenterRequest request = new UpdateCostCenterRequest("Operations", "Operations AR", "ACTIVE");
        when(organizationService.updateCostCenter(eq(costCenterId), any(UpdateCostCenterRequest.class)))
                .thenReturn(costCenter(costCenterId, UUID.randomUUID(), UUID.randomUUID()));

        mockMvc.perform(patch("/api/v1/organization/cost-centres/{id}", costCenterId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(costCenterId.toString()));

        verify(organizationService).updateCostCenter(costCenterId, request);
        verify(auditService).recordSensitiveWrite("cost_center", costCenterId);
    }

    @Test
    void readsAndActivatesDepartmentsThroughCanonicalLifecyclePaths() throws Exception {
        UUID departmentId = UUID.randomUUID();
        DepartmentResponse department = department(
                departmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        when(organizationService.getDepartment(departmentId)).thenReturn(department);
        when(organizationService.activateDepartment(departmentId)).thenReturn(department);
        when(organizationService.deactivateDepartment(departmentId)).thenReturn(department);

        mockMvc.perform(get("/api/v1/organization/departments/{id}", departmentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(departmentId.toString()));
        mockMvc.perform(post("/api/v1/organization/departments/{id}/activate", departmentId))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/organization/departments/{id}/deactivate", departmentId))
                .andExpect(status().isOk());

        verify(organizationService).getDepartment(departmentId);
        verify(organizationService).activateDepartment(departmentId);
        verify(organizationService).deactivateDepartment(departmentId);
    }

    @Test
    void readsAndActivatesCostCentresThroughCanonicalLifecyclePaths() throws Exception {
        UUID costCenterId = UUID.randomUUID();
        CostCenterResponse costCenter = costCenter(costCenterId, UUID.randomUUID(), UUID.randomUUID());
        when(organizationService.getCostCenter(costCenterId)).thenReturn(costCenter);
        when(organizationService.activateCostCenter(costCenterId)).thenReturn(costCenter);
        when(organizationService.deactivateCostCenter(costCenterId)).thenReturn(costCenter);

        mockMvc.perform(get("/api/v1/organization/cost-centres/{id}", costCenterId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(costCenterId.toString()));
        mockMvc.perform(post("/api/v1/organization/cost-centres/{id}/activate", costCenterId))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/organization/cost-centres/{id}/deactivate", costCenterId))
                .andExpect(status().isOk());

        verify(organizationService).getCostCenter(costCenterId);
        verify(organizationService).activateCostCenter(costCenterId);
        verify(organizationService).deactivateCostCenter(costCenterId);
    }

    private static CompanyResponse company(UUID companyId) {
        return new CompanyResponse(
                companyId,
                "Ikal",
                "Ikal",
                "IKAL",
                "SA",
                "Asia/Riyadh",
                "SAR",
                CompanyStatus.ACTIVE);
    }

    private static DepartmentResponse department(UUID departmentId, UUID companyId, UUID legalEntityId, UUID brandId) {
        return new DepartmentResponse(
                departmentId,
                companyId,
                legalEntityId,
                brandId,
                null,
                "ops",
                "Operations",
                "Operations AR",
                "ACTIVE");
    }

    private static CostCenterResponse costCenter(UUID costCenterId, UUID legalEntityId, UUID brandId) {
        return new CostCenterResponse(
                costCenterId,
                UUID.randomUUID(),
                legalEntityId,
                brandId,
                "ops",
                "Operations",
                "Operations AR",
                "ACTIVE");
    }
}
