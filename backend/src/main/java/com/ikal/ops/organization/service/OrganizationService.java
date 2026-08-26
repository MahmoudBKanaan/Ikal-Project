package com.ikal.ops.organization.service;

import com.ikal.ops.organization.dto.CompanyResponse;
import com.ikal.ops.organization.dto.CostCenterResponse;
import com.ikal.ops.organization.dto.CreateCostCenterRequest;
import com.ikal.ops.organization.dto.CreateDepartmentRequest;
import com.ikal.ops.organization.dto.DepartmentResponse;
import com.ikal.ops.organization.dto.UpdateCompanyRequest;
import com.ikal.ops.organization.dto.UpdateCostCenterRequest;
import com.ikal.ops.organization.dto.UpdateDepartmentRequest;
import java.util.List;
import java.util.UUID;

public interface OrganizationService {

    CompanyResponse getCompany();

    CompanyResponse updateCompany(UpdateCompanyRequest request);

    List<DepartmentResponse> getDepartments();

    DepartmentResponse getDepartment(UUID departmentId);

    DepartmentResponse createDepartment(CreateDepartmentRequest request);

    DepartmentResponse updateDepartment(UUID departmentId, UpdateDepartmentRequest request);

    DepartmentResponse activateDepartment(UUID departmentId);

    DepartmentResponse deactivateDepartment(UUID departmentId);

    List<CostCenterResponse> getCostCenters();

    CostCenterResponse getCostCenter(UUID costCenterId);

    CostCenterResponse createCostCenter(CreateCostCenterRequest request);

    CostCenterResponse updateCostCenter(UUID costCenterId, UpdateCostCenterRequest request);

    CostCenterResponse activateCostCenter(UUID costCenterId);

    CostCenterResponse deactivateCostCenter(UUID costCenterId);
}
