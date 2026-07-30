package com.ikal.ops.hr.service;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.dto.CreateEmployeeRequest;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sole creation boundary for company-scoped employee PII records. */
@Service
public class EmployeeCreationService {
    public static final String MANAGE_PERMISSION = "hr.employee.manage";

    private final EmployeeRepository employees;
    private final LegalEntityRepository legalEntities;
    private final BrandRepository brands;
    private final PermissionService permissions;

    public EmployeeCreationService(EmployeeRepository employees,
            LegalEntityRepository legalEntities, BrandRepository brands,
            PermissionService permissions) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
        this.legalEntities = Objects.requireNonNull(legalEntities, "legalEntities is required");
        this.brands = Objects.requireNonNull(brands, "brands is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
    }

    @Transactional
    public EmployeeResponse create(CreateEmployeeRequest request, CurrentUser actor) {
        CreateEmployeeRequest command = Objects.requireNonNull(request, "request is required");
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        UUID companyId = user.ikalCompanyId();
        permissions.require(user, MANAGE_PERMISSION, RequiredScope.ikalCompany(companyId));
        validateLegalEntity(command.legalEntityId(), companyId);
        Brand brand = validateBrand(command.brandId(), companyId);
        if (brand != null && command.legalEntityId() != null
                && brand.getLegalEntityId() != null
                && !command.legalEntityId().equals(brand.getLegalEntityId())) {
            throw BusinessRuleException.forMessageKey("business.employee.scope_mismatch");
        }
        if (employees.existsByIkalCompanyIdAndEmployeeNumberIgnoreCaseAndDeletedAtIsNull(
                companyId, command.employeeNumber().trim())) {
            throw BusinessRuleException.duplicateCode();
        }
        Employee employee = employees.save(new Employee(companyId, command.legalEntityId(),
                command.brandId(), command.employeeNumber(), command.fullNameEn(),
                command.fullNameAr(), command.phone(), command.email(), command.hireDate()));
        return toResponse(employee);
    }

    private void validateLegalEntity(UUID legalEntityId, UUID companyId) {
        if (legalEntityId == null) return;
        var legalEntity = legalEntities.findAccessibleById(legalEntityId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("legal_entity"));
        if (!legalEntity.belongsToIkalCompany(companyId)) {
            throw NotFoundOrAccessDeniedException.forResource("legal_entity");
        }
    }

    private Brand validateBrand(UUID brandId, UUID companyId) {
        if (brandId == null) return null;
        Brand brand = brands.findAccessibleById(brandId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        if (!brand.belongsToIkalCompany(companyId)) {
            throw NotFoundOrAccessDeniedException.forResource("brand");
        }
        return brand;
    }

    private static EmployeeResponse toResponse(Employee employee) {
        return new EmployeeResponse(employee.getId(), employee.getLegalEntityId(),
                employee.getBrandId(), employee.getEmployeeNumber(), employee.getFullNameEn(),
                employee.getFullNameAr(), employee.getPhone(), employee.getEmail(),
                employee.getHireDate(), employee.getStatus());
    }
}
