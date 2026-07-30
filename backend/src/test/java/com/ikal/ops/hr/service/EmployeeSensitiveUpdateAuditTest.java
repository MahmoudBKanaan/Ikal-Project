package com.ikal.ops.hr.service;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.dto.UpdateEmployeeRequest;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class EmployeeSensitiveUpdateAuditTest {
    @Mock private EmployeeRepository employees;
    @Mock private LegalEntityRepository legalEntities;
    @Mock private BrandRepository brands;
    @Mock private PermissionService permissions;
    @Mock private AuditService audit;

    @Test
    void noOpNormalizedUpdateDoesNotCreateFalseSensitiveUpdateAudit() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), companyId, "hr-manager",
                Set.of("hr.employee.sensitive.update"), Set.of());
        Employee employee = employee(companyId, legalEntityId);
        LegalEntity legalEntity = new LegalEntity(companyId, "Ikal", "إكال", "CR-1");
        RequiredScope scope = RequiredScope.legalEntity(legalEntityId);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employee.getId(), companyId))
                .thenReturn(Optional.of(employee));
        when(legalEntities.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(permissions.hasPermission(actor, "hr.employee.sensitive.update", scope)).thenReturn(true);

        new EmployeeUpdateService(employees, legalEntities, brands, permissions, audit).update(
                employee.getId(), new UpdateEmployeeRequest(legalEntityId, null,
                        " Employee ", " موظف ", " +966501234567 ", " EMPLOYEE@EXAMPLE.COM ",
                        LocalDate.of(2024, 1, 1)), actor);

        verify(audit, never()).recordEmployeeSensitiveDataUpdated(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    private static Employee employee(UUID companyId, UUID legalEntityId) throws Exception {
        Employee employee = new Employee(companyId, legalEntityId, null, "EMP-1", "Employee",
                "موظف", "+966501234567", "employee@example.com", LocalDate.of(2024, 1, 1));
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(employee, UUID.randomUUID());
        return employee;
    }
}
