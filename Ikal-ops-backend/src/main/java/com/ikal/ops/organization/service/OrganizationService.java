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

    DepartmentResponse createDepartment(CreateDepartmentRequest request);

    DepartmentResponse updateDepartment(UUID departmentId, UpdateDepartmentRequest request);

    List<CostCenterResponse> getCostCenters();

    CostCenterResponse createCostCenter(CreateCostCenterRequest request);

    CostCenterResponse updateCostCenter(UUID costCenterId, UpdateCostCenterRequest request);
}
