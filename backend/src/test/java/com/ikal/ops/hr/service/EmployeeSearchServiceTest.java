package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeSummary;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class EmployeeSearchServiceTest {
    @Mock private EmployeeRepository employees;
    @Mock private PermissionService permissions;

    @Test
    void searchesCompanyByScopesStatusAndNormalizedArabicTextWithoutContactPii() throws Exception {
        CurrentUser actor = actor();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        String normalized = ArabicSearchNormalizer.normalizeForSearch("أَحْمَد");
        Employee employee = employee(actor.ikalCompanyId(), legalEntityId, brandId);
        when(employees.searchAccessible(actor.ikalCompanyId(), legalEntityId, brandId,
                EmployeeStatus.ACTIVE, normalized)).thenReturn(List.of(employee));

        List<EmployeeSummary> result = new EmployeeSearchService(employees, permissions)
                .search(legalEntityId, brandId, EmployeeStatus.ACTIVE, " أَحْمَد ", actor);

        verify(permissions).require(actor, "hr.employee.read",
                RequiredScope.ikalCompany(actor.ikalCompanyId()));
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().fullNameAr()).isEqualTo("أحمد علي");
        assertThat(EmployeeSummary.class.getRecordComponents())
                .extracting(component -> component.getName())
                .doesNotContain("phone", "email", "ikalCompanyId", "normalizedSearchText");
    }

    @Test
    void blankQueryBecomesNullForUnfilteredTenantSearch() {
        CurrentUser actor = actor();
        when(employees.searchAccessible(actor.ikalCompanyId(), null, null, null, null))
                .thenReturn(List.of());

        assertThat(new EmployeeSearchService(employees, permissions)
                .search(null, null, null, " ", actor)).isEmpty();
        verify(employees).searchAccessible(actor.ikalCompanyId(), null, null, null, null);
    }

    @Test
    void normalizesArabicVariantsDiacriticsAndTatweelBeforeRepositorySearch() {
        CurrentUser actor = actor();
        String query = "إِبــراهيم السُّلَيمان";
        String normalized = ArabicSearchNormalizer.normalizeForSearch(query);
        when(employees.searchAccessible(actor.ikalCompanyId(), null, null, null, normalized))
                .thenReturn(List.of());

        assertThat(new EmployeeSearchService(employees, permissions)
                .search(null, null, null, query, actor)).isEmpty();

        assertThat(normalized).isEqualTo("ابراهيم السليمان");
        verify(employees).searchAccessible(
                actor.ikalCompanyId(), null, null, null, "ابراهيم السليمان");
    }

    private static Employee employee(UUID companyId, UUID legalEntityId, UUID brandId)
            throws Exception {
        Employee employee = new Employee(companyId, legalEntityId, brandId, "EMP-001",
                "Ahmed Ali", "أحمد علي", "+966501234567", "ahmed@example.com",
                LocalDate.of(2024, 1, 1));
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(employee, UUID.randomUUID());
        return employee;
    }

    private static CurrentUser actor() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "hr-reader",
                Set.of("hr.employee.read"), Set.of());
    }
}
