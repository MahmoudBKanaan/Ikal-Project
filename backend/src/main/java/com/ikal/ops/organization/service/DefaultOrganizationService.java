package com.ikal.ops.organization.service;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.organization.domain.CostCenter;
import com.ikal.ops.organization.domain.Department;
import com.ikal.ops.organization.domain.OrganizationalStatus;
import com.ikal.ops.organization.dto.CompanyResponse;
import com.ikal.ops.organization.dto.CostCenterResponse;
import com.ikal.ops.organization.dto.CreateCostCenterRequest;
import com.ikal.ops.organization.dto.CreateDepartmentRequest;
import com.ikal.ops.organization.dto.DepartmentResponse;
import com.ikal.ops.organization.dto.UpdateCompanyRequest;
import com.ikal.ops.organization.dto.UpdateCostCenterRequest;
import com.ikal.ops.organization.dto.UpdateDepartmentRequest;
import com.ikal.ops.organization.repository.CostCenterRepository;
import com.ikal.ops.organization.repository.DepartmentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Domain-backed organization administration for departments and cost centres. */
@Service
@Transactional(readOnly = true)
public class DefaultOrganizationService implements OrganizationService {
    private static final String DEPARTMENT_READ = "organization.department.read";
    private static final String DEPARTMENT_MANAGE = "organization.department.manage";
    private static final String COST_CENTER_READ = "accounting.cost_center.read";
    private static final String COST_CENTER_MANAGE = "accounting.cost_center.manage";

    private final CurrentUserResolver currentUserResolver;
    private final PermissionService permissionService;
    private final CompanyReadService companyReadService;
    private final CompanyUpdateService companyUpdateService;
    private final DepartmentRepository departments;
    private final CostCenterRepository costCenters;
    private final LegalEntityRepository legalEntities;
    private final BrandRepository brands;

    public DefaultOrganizationService(
            CurrentUserResolver currentUserResolver,
            PermissionService permissionService,
            CompanyReadService companyReadService,
            CompanyUpdateService companyUpdateService,
            DepartmentRepository departments,
            CostCenterRepository costCenters,
            LegalEntityRepository legalEntities,
            BrandRepository brands) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver);
        this.permissionService = Objects.requireNonNull(permissionService);
        this.companyReadService = Objects.requireNonNull(companyReadService);
        this.companyUpdateService = Objects.requireNonNull(companyUpdateService);
        this.departments = Objects.requireNonNull(departments);
        this.costCenters = Objects.requireNonNull(costCenters);
        this.legalEntities = Objects.requireNonNull(legalEntities);
        this.brands = Objects.requireNonNull(brands);
    }

    @Override
    public CompanyResponse getCompany() {
        return companyReadService.getCompany();
    }

    @Override
    public CompanyResponse updateCompany(UpdateCompanyRequest request) {
        return companyUpdateService.updateCompany(request);
    }

    @Override
    public List<DepartmentResponse> getDepartments() {
        CurrentUser actor = require(DEPARTMENT_READ);
        return departments.searchAccessible(actor.ikalCompanyId()).stream()
                .map(DefaultOrganizationService::toDepartment)
                .toList();
    }

    @Override
    public DepartmentResponse getDepartment(UUID departmentId) {
        CurrentUser actor = require(DEPARTMENT_READ);
        return toDepartment(accessibleDepartment(departmentId, actor.ikalCompanyId()));
    }

    @Override
    @Transactional
    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = require(DEPARTMENT_MANAGE);
        if (!actor.ikalCompanyId().equals(request.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("department");
        }
        requireHierarchy(request.legalEntityId(), request.brandId(), actor.ikalCompanyId(), "department");
        String code = Department.normalizeCode(request.code());
        if (departments.existsByCompanyAndCode(actor.ikalCompanyId(), code, null)) {
            throw BusinessRuleException.duplicateCode();
        }
        UUID parentId = request.parentId();
        if (parentId != null) {
            accessibleDepartment(parentId, actor.ikalCompanyId());
        }
        Department saved = departments.save(new Department(
                actor.ikalCompanyId(),
                request.legalEntityId(),
                request.brandId(),
                code,
                request.nameEn(),
                request.nameAr(),
                parentId));
        return toDepartment(saved);
    }

    @Override
    @Transactional
    public DepartmentResponse updateDepartment(UUID departmentId, UpdateDepartmentRequest request) {
        Objects.requireNonNull(departmentId, "departmentId is required");
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = require(DEPARTMENT_MANAGE);
        Department department = accessibleDepartment(departmentId, actor.ikalCompanyId());
        department.rename(request.nameEn(), request.nameAr());
        if (request.parentId() != null || department.getParentId() != null) {
            UUID parentId = request.parentId();
            if (parentId != null) {
                rejectCycle(departmentId, parentId, actor.ikalCompanyId());
            }
            department.reparent(parentId);
        }
        if (request.status() != null && !request.status().isBlank()) {
            OrganizationalStatus status = OrganizationalStatus.valueOf(request.status().trim());
            if (status == OrganizationalStatus.ACTIVE) {
                department.activate();
            } else {
                department.deactivate();
            }
        }
        return toDepartment(departments.save(department));
    }

    @Override
    @Transactional
    public DepartmentResponse activateDepartment(UUID departmentId) {
        CurrentUser actor = require(DEPARTMENT_MANAGE);
        Department department = accessibleDepartment(departmentId, actor.ikalCompanyId());
        if (department.getStatus() != OrganizationalStatus.ACTIVE) {
            department.activate();
            department = departments.save(department);
        }
        return toDepartment(department);
    }

    @Override
    @Transactional
    public DepartmentResponse deactivateDepartment(UUID departmentId) {
        CurrentUser actor = require(DEPARTMENT_MANAGE);
        Department department = accessibleDepartment(departmentId, actor.ikalCompanyId());
        if (department.getStatus() != OrganizationalStatus.INACTIVE) {
            department.deactivate();
            department = departments.save(department);
        }
        return toDepartment(department);
    }

    @Override
    public List<CostCenterResponse> getCostCenters() {
        CurrentUser actor = require(COST_CENTER_READ);
        return costCenters.searchAccessible(actor.ikalCompanyId()).stream()
                .map(DefaultOrganizationService::toCostCenter)
                .toList();
    }

    @Override
    public CostCenterResponse getCostCenter(UUID costCenterId) {
        CurrentUser actor = require(COST_CENTER_READ);
        return toCostCenter(accessibleCostCenter(costCenterId, actor.ikalCompanyId()));
    }

    @Override
    @Transactional
    public CostCenterResponse createCostCenter(CreateCostCenterRequest request) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = require(COST_CENTER_MANAGE);
        requireHierarchy(request.legalEntityId(), request.brandId(), actor.ikalCompanyId(), "cost centre");
        String code = CostCenter.normalizeCode(request.code());
        if (costCenters.existsByLegalEntityAndCode(request.legalEntityId(), code, null)) {
            throw BusinessRuleException.duplicateCode();
        }
        CostCenter saved = costCenters.save(new CostCenter(
                actor.ikalCompanyId(),
                request.legalEntityId(),
                request.brandId(),
                code,
                request.nameEn(),
                request.nameAr()));
        return toCostCenter(saved);
    }

    @Override
    @Transactional
    public CostCenterResponse updateCostCenter(UUID costCenterId, UpdateCostCenterRequest request) {
        Objects.requireNonNull(costCenterId, "costCenterId is required");
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = require(COST_CENTER_MANAGE);
        CostCenter costCenter = accessibleCostCenter(costCenterId, actor.ikalCompanyId());
        costCenter.rename(request.nameEn(), request.nameAr());
        if (request.status() != null && !request.status().isBlank()) {
            OrganizationalStatus status = OrganizationalStatus.valueOf(request.status().trim());
            if (status == OrganizationalStatus.ACTIVE) {
                costCenter.activate();
            } else {
                costCenter.deactivate();
            }
        }
        return toCostCenter(costCenters.save(costCenter));
    }

    @Override
    @Transactional
    public CostCenterResponse activateCostCenter(UUID costCenterId) {
        CurrentUser actor = require(COST_CENTER_MANAGE);
        CostCenter costCenter = accessibleCostCenter(costCenterId, actor.ikalCompanyId());
        if (costCenter.getStatus() != OrganizationalStatus.ACTIVE) {
            costCenter.activate();
            costCenter = costCenters.save(costCenter);
        }
        return toCostCenter(costCenter);
    }

    @Override
    @Transactional
    public CostCenterResponse deactivateCostCenter(UUID costCenterId) {
        CurrentUser actor = require(COST_CENTER_MANAGE);
        CostCenter costCenter = accessibleCostCenter(costCenterId, actor.ikalCompanyId());
        if (costCenter.getStatus() != OrganizationalStatus.INACTIVE) {
            costCenter.deactivate();
            costCenter = costCenters.save(costCenter);
        }
        return toCostCenter(costCenter);
    }

    private CurrentUser require(String permission) {
        CurrentUser actor = currentUserResolver.currentUser();
        permissionService.require(actor, permission, RequiredScope.ikalCompany(actor.ikalCompanyId()));
        return actor;
    }

    private void requireHierarchy(UUID legalEntityId, UUID brandId, UUID companyId, String resource) {
        if (brandId == null) {
            throw NotFoundOrAccessDeniedException.forResource(resource);
        }
        LegalEntity legalEntity = legalEntities.findAccessibleById(legalEntityId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("legal entity"));
        if (!companyId.equals(legalEntity.getIkalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("legal entity");
        }
        Brand brand = brands.findAccessibleById(brandId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        if (!companyId.equals(brand.getIkalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("brand");
        }
        if (brand.getLegalEntityId() != null && !brand.getLegalEntityId().equals(legalEntityId)) {
            throw NotFoundOrAccessDeniedException.forResource("brand");
        }
    }

    private Department accessibleDepartment(UUID departmentId, UUID companyId) {
        return departments.findAccessibleById(departmentId, companyId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("department"));
    }

    private CostCenter accessibleCostCenter(UUID costCenterId, UUID companyId) {
        return costCenters.findAccessibleById(costCenterId, companyId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("cost centre"));
    }

    private void rejectCycle(UUID departmentId, UUID parentId, UUID companyId) {
        if (departmentId.equals(parentId)) {
            throw BusinessRuleException.forMessageKey("business.hierarchy.cycle");
        }
        UUID cursor = parentId;
        Set<UUID> seen = new HashSet<>();
        while (cursor != null && seen.add(cursor)) {
            if (cursor.equals(departmentId)) {
                throw BusinessRuleException.forMessageKey("business.hierarchy.cycle");
            }
            cursor = accessibleDepartment(cursor, companyId).getParentId();
        }
    }

    private static DepartmentResponse toDepartment(Department department) {
        return new DepartmentResponse(
                department.getId(),
                department.getIkalCompanyId(),
                department.getLegalEntityId(),
                department.getBrandId(),
                department.getParentId(),
                department.getCode(),
                department.getNameEn(),
                department.getNameAr(),
                department.getStatus().name());
    }

    private static CostCenterResponse toCostCenter(CostCenter costCenter) {
        return new CostCenterResponse(
                costCenter.getId(),
                costCenter.getIkalCompanyId(),
                costCenter.getLegalEntityId(),
                costCenter.getBrandId(),
                costCenter.getCode(),
                costCenter.getNameEn(),
                costCenter.getNameAr(),
                costCenter.getStatus().name());
    }
}
