package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.CreateEmployeeRequest;
import com.ikal.ops.hr.dto.EmployeeResponse;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class EmployeeCreationServiceTest {
    @Mock private EmployeeRepository employees;
    @Mock private LegalEntityRepository legalEntities;
    @Mock private BrandRepository brands;
    @Mock private PermissionService permissions;

    @Test
    void createsEmployeeInAuthenticatedCompanyWithValidatedOptionalScopes() throws Exception {
        CurrentUser actor = actor();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        LegalEntity legalEntity = new LegalEntity(actor.ikalCompanyId(), "Ikal", "إكال", "CR-1");
        Brand brand = org.mockito.Mockito.mock(Brand.class);
        when(brand.belongsToIkalCompany(actor.ikalCompanyId())).thenReturn(true);
        when(brand.getLegalEntityId()).thenReturn(legalEntityId);
        when(legalEntities.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(employees.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee saved = invocation.getArgument(0);
            setId(saved, UUID.randomUUID());
            return saved;
        });
        CreateEmployeeRequest request = request(legalEntityId, brandId, " EMP-001 ");

        EmployeeResponse response = service().create(request, actor);

        verify(permissions).require(actor, "hr.employee.manage",
                RequiredScope.ikalCompany(actor.ikalCompanyId()));
        ArgumentCaptor<Employee> saved = ArgumentCaptor.forClass(Employee.class);
        verify(employees).save(saved.capture());
        assertThat(saved.getValue().getIkalCompanyId()).isEqualTo(actor.ikalCompanyId());
        assertThat(response.employeeNumber()).isEqualTo("EMP-001");
        assertThat(response.fullNameAr()).isEqualTo("أحمد علي");
        assertThat(response.status()).isEqualTo(EmployeeStatus.ACTIVE);
    }

    @Test
    void rejectsDuplicateNumberBeforePersistingPii() {
        CurrentUser actor = actor();
        when(employees.existsByIkalCompanyIdAndEmployeeNumberIgnoreCaseAndDeletedAtIsNull(
                actor.ikalCompanyId(), "EMP-001")).thenReturn(true);

        assertThatThrownBy(() -> service().create(request(null, null, "EMP-001"), actor))
                .isInstanceOf(BusinessRuleException.class);
        verify(employees, never()).save(any());
    }

    @Test
    void rejectsMissingOrCrossTenantOwnershipWithoutPersistingEmployee() {
        CurrentUser actor = actor();
        UUID legalEntityId = UUID.randomUUID();
        when(legalEntities.findAccessibleById(legalEntityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().create(
                request(legalEntityId, null, "EMP-001"), actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(employees, never()).save(any());
    }

    private EmployeeCreationService service() {
        return new EmployeeCreationService(employees, legalEntities, brands, permissions);
    }

    private static CreateEmployeeRequest request(UUID legalEntityId, UUID brandId, String number) {
        return new CreateEmployeeRequest(legalEntityId, brandId, number, "Ahmed Ali", "أحمد علي",
                "+966501234567", "ahmed@example.com", LocalDate.of(2026, 7, 14));
    }

    private static CurrentUser actor() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "hr-manager",
                Set.of("hr.employee.manage"), Set.of());
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
