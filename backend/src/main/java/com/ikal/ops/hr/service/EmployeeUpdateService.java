package com.ikal.ops.hr.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.dto.UpdateEmployeeRequest;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

/** Permissioned update boundary for sensitive employee profile data. */
@Service
public class EmployeeUpdateService {
    private final EmployeeRepository employees;
    private final LegalEntityRepository legalEntities;
    private final BrandRepository brands;
    private final PermissionService permissions;
    private final AuditService audit;

    public EmployeeUpdateService(EmployeeRepository employees,
            LegalEntityRepository legalEntities, BrandRepository brands,
            PermissionService permissions, AuditService audit) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
        this.legalEntities = Objects.requireNonNull(legalEntities, "legalEntities is required");
        this.brands = Objects.requireNonNull(brands, "brands is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
        this.audit = Objects.requireNonNull(audit, "audit is required");
    }

    @Transactional
    public EmployeeResponse update(UUID id, UpdateEmployeeRequest request, CurrentUser actor) {
        Objects.requireNonNull(id, "employee id is required");
        UpdateEmployeeRequest command = Objects.requireNonNull(request, "request is required");
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        UUID companyId = user.ikalCompanyId();
        Employee employee = employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, companyId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("employee"));
        validateLegalEntity(command.legalEntityId(), companyId);
        Brand brand = validateBrand(command.brandId(), companyId);
        if (brand != null && command.legalEntityId() != null
                && brand.getLegalEntityId() != null
                && !command.legalEntityId().equals(brand.getLegalEntityId())) {
            throw BusinessRuleException.forMessageKey("business.employee.scope_mismatch");
        }
        RequiredScope authorizedScope = requireSensitiveUpdate(
                command.legalEntityId(), command.brandId(), user);
        UUID previousLegalEntityId = employee.getLegalEntityId();
        UUID previousBrandId = employee.getBrandId();
        String previousNameEn = employee.getFullNameEn();
        String previousNameAr = employee.getFullNameAr();
        String previousPhone = employee.getPhone();
        String previousEmail = employee.getEmail();
        java.time.LocalDate previousHireDate = employee.getHireDate();
        employee.update(command.legalEntityId(), command.brandId(), command.fullNameEn(),
                command.fullNameAr(), command.phone(), command.email(), command.hireDate());
        Set<String> changedFields = new TreeSet<>();
        addChanged(changedFields, "legalEntityId", previousLegalEntityId, employee.getLegalEntityId());
        addChanged(changedFields, "brandId", previousBrandId, employee.getBrandId());
        addChanged(changedFields, "fullNameEn", previousNameEn, employee.getFullNameEn());
        addChanged(changedFields, "fullNameAr", previousNameAr, employee.getFullNameAr());
        addChanged(changedFields, "phone", previousPhone, employee.getPhone());
        addChanged(changedFields, "email", previousEmail, employee.getEmail());
        addChanged(changedFields, "hireDate", previousHireDate, employee.getHireDate());
        if (!changedFields.isEmpty()) {
            audit.recordEmployeeSensitiveDataUpdated(user.ikalCompanyId(), user.userId(),
                    employee.getId(), authorizedScope, changedFields);
        }
        return toResponse(employee);
    }

    private RequiredScope requireSensitiveUpdate(
            UUID legalEntityId, UUID brandId, CurrentUser user) {
        List<RequiredScope> candidates = new ArrayList<>(2);
        if (legalEntityId != null) candidates.add(RequiredScope.legalEntity(legalEntityId));
        if (brandId != null) candidates.add(RequiredScope.brand(brandId));
        RequiredScope granted = candidates.stream()
                .filter(scope -> permissions.hasPermission(
                        user, "hr.employee.sensitive.update", scope))
                .findFirst().orElse(null);
        if (granted != null) return granted;
        if (!candidates.isEmpty()) {
            permissions.require(user, "hr.employee.sensitive.update", candidates.getFirst());
        }
        throw new AccessDeniedException(
                "employee sensitive updates require legal-entity or brand scope");
    }

    private static void addChanged(Set<String> fields, String field,
            Object previous, Object current) {
        if (!Objects.equals(previous, current)) fields.add(field);
    }

    private void validateLegalEntity(UUID id, UUID companyId) {
        if (id == null) return;
        var entity = legalEntities.findAccessibleById(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("legal_entity"));
        if (!entity.belongsToIkalCompany(companyId)) {
            throw NotFoundOrAccessDeniedException.forResource("legal_entity");
        }
    }

    private Brand validateBrand(UUID id, UUID companyId) {
        if (id == null) return null;
        Brand brand = brands.findAccessibleById(id)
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
