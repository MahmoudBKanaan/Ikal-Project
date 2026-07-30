package com.ikal.ops.organization.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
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
import com.ikal.ops.organization.service.OrganizationAuditService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrganizationController {

    private final OrganizationService organizationService;
    private final CompanyReadService companyReadService;
    private final CompanyUpdateService companyUpdateService;
    private final OrganizationAuditService auditService;

    public OrganizationController(
            OrganizationService organizationService,
            CompanyReadService companyReadService,
            CompanyUpdateService companyUpdateService,
            OrganizationAuditService auditService) {
        this.organizationService = organizationService;
        this.companyReadService = companyReadService;
        this.companyUpdateService = companyUpdateService;
        this.auditService = auditService;
    }

    @GetMapping("/api/v1/ikal/company")
    public ApiResponse<CompanyResponse> getCompany() {
        CompanyResponse response = companyReadService.getCompany();
        auditService.recordSensitiveRead("ikal_company", response.id());
        return success(response);
    }

    @PatchMapping("/api/v1/ikal/company")
    public ApiResponse<CompanyResponse> updateCompany(@Valid @RequestBody UpdateCompanyRequest request) {
        CompanyResponse response = companyUpdateService.updateCompany(request);
        return success(response);
    }

    @GetMapping("/api/v1/departments")
    public ApiResponse<List<DepartmentResponse>> getDepartments() {
        return success(organizationService.getDepartments());
    }

    @PostMapping("/api/v1/departments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DepartmentResponse> createDepartment(@Valid @RequestBody CreateDepartmentRequest request) {
        DepartmentResponse response = organizationService.createDepartment(request);
        auditService.recordSensitiveWrite("department", response.id());
        return success(response);
    }

    @PatchMapping("/api/v1/departments/{departmentId}")
    public ApiResponse<DepartmentResponse> updateDepartment(
            @PathVariable UUID departmentId,
            @Valid @RequestBody UpdateDepartmentRequest request) {
        DepartmentResponse response = organizationService.updateDepartment(departmentId, request);
        auditService.recordSensitiveWrite("department", departmentId);
        return success(response);
    }

    @GetMapping("/api/v1/cost-centers")
    public ApiResponse<List<CostCenterResponse>> getCostCenters() {
        return success(organizationService.getCostCenters());
    }

    @PostMapping("/api/v1/cost-centers")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CostCenterResponse> createCostCenter(@Valid @RequestBody CreateCostCenterRequest request) {
        CostCenterResponse response = organizationService.createCostCenter(request);
        auditService.recordSensitiveWrite("cost_center", response.id());
        return success(response);
    }

    @PatchMapping("/api/v1/cost-centers/{costCenterId}")
    public ApiResponse<CostCenterResponse> updateCostCenter(
            @PathVariable UUID costCenterId,
            @Valid @RequestBody UpdateCostCenterRequest request) {
        CostCenterResponse response = organizationService.updateCostCenter(costCenterId, request);
        auditService.recordSensitiveWrite("cost_center", costCenterId);
        return success(response);
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
