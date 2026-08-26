package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.hr.domain.DocumentType;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeAssignment;
import com.ikal.ops.hr.domain.EmployeeAssignmentStatus;
import com.ikal.ops.hr.domain.EmployeeDocument;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator;
import com.ikal.ops.hr.dto.EmployeeSummary;
import com.ikal.ops.hr.repository.EmployeeAssignmentRepository;
import com.ikal.ops.hr.repository.EmployeeDocumentRepository;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class EmployeeSearchServiceTest {
    @Mock private EmployeeRepository employees;
    @Mock private EmployeeAssignmentRepository assignments;
    @Mock private EmployeeDocumentRepository documents;
    @Mock private PermissionService permissions;

    @Test
    void returnsPagedPrivacyMinimalAssignmentAndExpiredDocumentSummary() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser actor = actor(companyId, ScopeType.BRAND, brandId);
        Employee employee = employee(companyId, legalEntityId, brandId);
        EmployeeAssignment assignment = new EmployeeAssignment(
                companyId,
                employee.getId(),
                legalEntityId,
                brandId,
                outletId,
                departmentId,
                "Barista",
                "باريستا",
                LocalDate.of(2025, 1, 1),
                null);
        EmployeeDocument expiredDocument = new EmployeeDocument(
                companyId,
                employee.getId(),
                DocumentType.IQAMA,
                UUID.randomUUID(),
                LocalDate.of(2026, 7, 31));
        when(employees.searchAccessible(
                        eq(companyId),
                        eq(legalEntityId),
                        eq(brandId),
                        eq(outletId),
                        eq(departmentId),
                        eq(EmployeeStatus.ACTIVE),
                        eq(EmployeeDocumentExpiryIndicator.EXPIRED),
                        eq("احمد"),
                        eq(LocalDate.of(2026, 8, 23)),
                        eq(LocalDate.of(2026, 9, 22)),
                        eq(false),
                        anyCollection(),
                        anyCollection(),
                        anyCollection(),
                        anyCollection(),
                        any()))
                .thenReturn(new PageImpl<>(List.of(employee), PageRequest.of(1, 10), 25));
        when(assignments
                        .findAllByEmployeeIdInAndIkalCompanyIdAndStatusAndDeletedAtIsNullOrderByStartDateDescIdAsc(
                                List.of(employee.getId()), companyId, EmployeeAssignmentStatus.ACTIVE))
                .thenReturn(List.of(assignment));
        when(documents.findAllByEmployeeIdInAndIkalCompanyIdAndDeletedAtIsNull(
                        List.of(employee.getId()), companyId))
                .thenReturn(List.of(expiredDocument));

        var result = service().search(
                legalEntityId,
                departmentId,
                brandId,
                outletId,
                EmployeeStatus.ACTIVE,
                EmployeeDocumentExpiryIndicator.EXPIRED,
                " أَحْمَد ",
                new PaginationRequest(1, 10),
                actor);

        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(10);
        assertThat(result.totalElements()).isEqualTo(25);
        assertThat(result.totalPages()).isEqualTo(3);
        assertThat(result.hasNext()).isTrue();
        assertThat(result.hasPrevious()).isTrue();
        assertThat(result.content()).singleElement().satisfies(summary -> {
            assertThat(summary.departmentId()).isEqualTo(departmentId);
            assertThat(summary.brandId()).isEqualTo(brandId);
            assertThat(summary.outletId()).isEqualTo(outletId);
            assertThat(summary.documentExpiryIndicator())
                    .isEqualTo(EmployeeDocumentExpiryIndicator.EXPIRED);
            assertThat(summary.nearestDocumentExpiryDate()).isEqualTo(LocalDate.of(2026, 7, 31));
        });
        verify(permissions).require(
                actor, "hr.employee.read", RequiredScope.ikalCompany(companyId));
        assertThat(EmployeeSummary.class.getRecordComponents())
                .extracting(component -> component.getName())
                .doesNotContain(
                        "phone",
                        "email",
                        "ikalCompanyId",
                        "normalizedSearchText",
                        "documentType",
                        "fileId");
    }

    @Test
    void passesOnlyExactActorScopesAndDoesNotTreatLegalEntityAsBrandOrOutlet() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser actor = actor(companyId, ScopeType.LEGAL_ENTITY, legalEntityId);
        when(employees.searchAccessible(
                        eq(companyId),
                        eq(null),
                        eq(null),
                        eq(null),
                        eq(null),
                        eq(null),
                        eq(null),
                        eq(null),
                        any(),
                        any(),
                        eq(false),
                        anyCollection(),
                        anyCollection(),
                        anyCollection(),
                        anyCollection(),
                        any()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        service().search(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                PaginationRequest.defaults(),
                actor);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<UUID>> legalScopes = ArgumentCaptor.forClass(Set.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<UUID>> brandScopes = ArgumentCaptor.forClass(Set.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<UUID>> outletScopes = ArgumentCaptor.forClass(Set.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<UUID>> departmentScopes = ArgumentCaptor.forClass(Set.class);
        verify(employees).searchAccessible(
                eq(companyId),
                eq(null),
                eq(null),
                eq(null),
                eq(null),
                eq(null),
                eq(null),
                eq(null),
                any(),
                any(),
                eq(false),
                legalScopes.capture(),
                brandScopes.capture(),
                outletScopes.capture(),
                departmentScopes.capture(),
                any());
        assertThat(legalScopes.getValue()).containsExactly(legalEntityId);
        assertThat(brandScopes.getValue()).doesNotContain(legalEntityId);
        assertThat(outletScopes.getValue()).doesNotContain(legalEntityId);
        assertThat(departmentScopes.getValue()).doesNotContain(legalEntityId);
    }

    @Test
    void normalizesSearchAndReturnsBoundedEmptyPage() {
        UUID companyId = UUID.randomUUID();
        CurrentUser actor = actor(companyId, ScopeType.DEPARTMENT, UUID.randomUUID());
        String normalized = ArabicSearchNormalizer.normalizeForSearch("إِبــراهيم السُّلَيمان");
        when(employees.searchAccessible(
                        eq(companyId),
                        eq(null),
                        eq(null),
                        eq(null),
                        eq(null),
                        eq(null),
                        eq(null),
                        eq(normalized),
                        any(),
                        any(),
                        anyBoolean(),
                        anyCollection(),
                        anyCollection(),
                        anyCollection(),
                        anyCollection(),
                        any()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 5), 0));

        var result = service().search(
                null,
                null,
                null,
                null,
                null,
                null,
                "إِبــراهيم السُّلَيمان",
                new PaginationRequest(0, 5),
                actor);

        assertThat(normalized).isEqualTo("ابراهيم السليمان");
        assertThat(result.content()).isEmpty();
        assertThat(result.size()).isEqualTo(5);
        assertThat(result.totalElements()).isZero();
    }

    private EmployeeSearchService service() {
        return new EmployeeSearchService(
                employees,
                assignments,
                documents,
                permissions,
                Clock.fixed(Instant.parse("2026-08-23T12:00:00Z"), ZoneOffset.UTC));
    }

    private static Employee employee(UUID companyId, UUID legalEntityId, UUID brandId)
            throws Exception {
        Employee employee = new Employee(
                companyId,
                legalEntityId,
                brandId,
                "EMP-001",
                "Ahmed Ali",
                "أحمد علي",
                "+966501234567",
                "ahmed@example.com",
                LocalDate.of(2024, 1, 1));
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(employee, UUID.randomUUID());
        return employee;
    }

    private static CurrentUser actor(UUID companyId, ScopeType type, UUID resourceId) {
        return new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "hr-reader",
                Set.of("hr.employee.read"),
                Set.of(ResolvedScope.of(type, resourceId)));
    }
}
