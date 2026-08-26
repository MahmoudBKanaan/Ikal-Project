package com.ikal.ops.hr.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.hr.domain.DocumentStatus;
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
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Exact-scope, paged, data-minimized employee management search. */
@Service
public class EmployeeSearchService {
    public static final String READ_PERMISSION = "hr.employee.read";
    private static final UUID EMPTY_SCOPE_SENTINEL = new UUID(0L, 0L);
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Riyadh");
    private static final int EXPIRING_SOON_DAYS = 30;

    private final EmployeeRepository employees;
    private final EmployeeAssignmentRepository assignments;
    private final EmployeeDocumentRepository documents;
    private final PermissionService permissions;
    private final Clock clock;

    @Autowired
    public EmployeeSearchService(
            EmployeeRepository employees,
            EmployeeAssignmentRepository assignments,
            EmployeeDocumentRepository documents,
            PermissionService permissions) {
        this(employees, assignments, documents, permissions, Clock.systemUTC());
    }

    EmployeeSearchService(
            EmployeeRepository employees,
            EmployeeAssignmentRepository assignments,
            EmployeeDocumentRepository documents,
            PermissionService permissions,
            Clock clock) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
        this.assignments = Objects.requireNonNull(assignments, "assignments is required");
        this.documents = Objects.requireNonNull(documents, "documents is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeSummary> search(
            UUID legalEntityId,
            UUID departmentId,
            UUID brandId,
            UUID outletId,
            EmployeeStatus status,
            EmployeeDocumentExpiryIndicator documentExpiryIndicator,
            String query,
            PaginationRequest pagination,
            CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        Objects.requireNonNull(pagination, "pagination is required");
        permissions.require(
                user, READ_PERMISSION, RequiredScope.ikalCompany(user.ikalCompanyId()));
        String normalized = normalizedQuery(query);
        LocalDate today = LocalDate.now(clock.withZone(BUSINESS_ZONE));
        LocalDate expiringThrough = today.plusDays(EXPIRING_SOON_DAYS);
        ScopeAccess access = ScopeAccess.from(user);
        Sort stableSort = Sort.by("employeeNumber").ascending().and(Sort.by("id").ascending());
        Page<Employee> page = employees.searchAccessible(
                user.ikalCompanyId(),
                legalEntityId,
                brandId,
                outletId,
                departmentId,
                status,
                documentExpiryIndicator,
                normalized,
                today,
                expiringThrough,
                access.companyWide(),
                nonEmpty(access.legalEntityIds()),
                nonEmpty(access.brandIds()),
                nonEmpty(access.outletIds()),
                nonEmpty(access.departmentIds()),
                pagination.toPageable(stableSort));
        if (page.isEmpty()) {
            return PageResponse.of(List.of(), pagination, page.getTotalElements());
        }

        List<UUID> employeeIds = page.getContent().stream().map(Employee::getId).toList();
        Map<UUID, EmployeeAssignment> activeAssignments = activeAssignments(employeeIds, user.ikalCompanyId());
        Map<UUID, List<EmployeeDocument>> employeeDocuments = documents(employeeIds, user.ikalCompanyId());
        List<EmployeeSummary> summaries = page.getContent().stream()
                .map(employee -> summary(
                        employee,
                        activeAssignments.get(employee.getId()),
                        employeeDocuments.getOrDefault(employee.getId(), List.of()),
                        today,
                        expiringThrough))
                .toList();
        return PageResponse.of(summaries, pagination, page.getTotalElements());
    }

    private Map<UUID, EmployeeAssignment> activeAssignments(
            Collection<UUID> employeeIds, UUID companyId) {
        Map<UUID, EmployeeAssignment> result = new HashMap<>();
        assignments
                .findAllByEmployeeIdInAndIkalCompanyIdAndStatusAndDeletedAtIsNullOrderByStartDateDescIdAsc(
                        employeeIds, companyId, EmployeeAssignmentStatus.ACTIVE)
                .forEach(assignment -> result.putIfAbsent(assignment.getEmployeeId(), assignment));
        return result;
    }

    private Map<UUID, List<EmployeeDocument>> documents(
            Collection<UUID> employeeIds, UUID companyId) {
        Map<UUID, List<EmployeeDocument>> result = new HashMap<>();
        documents.findAllByEmployeeIdInAndIkalCompanyIdAndDeletedAtIsNull(employeeIds, companyId)
                .forEach(document -> result
                        .computeIfAbsent(document.getEmployeeId(), ignored -> new ArrayList<>())
                        .add(document));
        return result;
    }

    private static EmployeeSummary summary(
            Employee employee,
            EmployeeAssignment assignment,
            List<EmployeeDocument> documents,
            LocalDate today,
            LocalDate expiringThrough) {
        DocumentAlert alert = DocumentAlert.from(documents, today, expiringThrough);
        return new EmployeeSummary(
                employee.getId(),
                assignment != null && assignment.getLegalEntityId() != null
                        ? assignment.getLegalEntityId()
                        : employee.getLegalEntityId(),
                assignment == null ? null : assignment.getDepartmentId(),
                assignment != null && assignment.getBrandId() != null
                        ? assignment.getBrandId()
                        : employee.getBrandId(),
                assignment == null ? null : assignment.getOutletId(),
                employee.getEmployeeNumber(),
                employee.getFullNameEn(),
                employee.getFullNameAr(),
                employee.getHireDate(),
                employee.getStatus(),
                alert.indicator(),
                alert.nearestExpiryDate());
    }

    private static String normalizedQuery(String query) {
        if (!StringUtils.hasText(query)) return null;
        String trimmed = query.trim();
        if (trimmed.codePointCount(0, trimmed.length()) > 200) {
            throw new IllegalArgumentException("query must not exceed 200 characters");
        }
        return ArabicSearchNormalizer.normalizeForSearch(trimmed);
    }

    private static Set<UUID> nonEmpty(Set<UUID> values) {
        return values.isEmpty() ? Set.of(EMPTY_SCOPE_SENTINEL) : values;
    }

    private record ScopeAccess(
            boolean companyWide,
            Set<UUID> legalEntityIds,
            Set<UUID> brandIds,
            Set<UUID> outletIds,
            Set<UUID> departmentIds) {
        static ScopeAccess from(CurrentUser user) {
            boolean companyWide = user.isCeo() || user.scopes().stream().anyMatch(scope ->
                    scope.type() == ScopeType.IKAL_COMPANY
                            && scope.resourceId().equals(user.ikalCompanyId()));
            return new ScopeAccess(
                    companyWide,
                    ids(user.scopes(), ScopeType.LEGAL_ENTITY),
                    ids(user.scopes(), ScopeType.BRAND),
                    ids(user.scopes(), ScopeType.OUTLET),
                    ids(user.scopes(), ScopeType.DEPARTMENT));
        }

        private static Set<UUID> ids(Set<ResolvedScope> scopes, ScopeType type) {
            LinkedHashSet<UUID> ids = new LinkedHashSet<>();
            scopes.stream()
                    .filter(scope -> scope.type() == type)
                    .map(ResolvedScope::resourceId)
                    .forEach(ids::add);
            return Set.copyOf(ids);
        }
    }

    private record DocumentAlert(
            EmployeeDocumentExpiryIndicator indicator, LocalDate nearestExpiryDate) {
        static DocumentAlert from(
                List<EmployeeDocument> documents, LocalDate today, LocalDate expiringThrough) {
            List<EmployeeDocument> relevant = documents.stream()
                    .filter(document -> document.getStatus() != DocumentStatus.REVOKED)
                    .toList();
            LocalDate nearest = relevant.stream()
                    .map(EmployeeDocument::getExpiresAt)
                    .filter(Objects::nonNull)
                    .min(Comparator.naturalOrder())
                    .orElse(null);
            boolean expired = relevant.stream().anyMatch(document ->
                    document.getStatus() == DocumentStatus.EXPIRED
                            || (document.getStatus() == DocumentStatus.ACTIVE
                                    && document.getExpiresAt() != null
                                    && document.getExpiresAt().isBefore(today)));
            if (expired) return new DocumentAlert(EmployeeDocumentExpiryIndicator.EXPIRED, nearest);
            boolean expiringSoon = relevant.stream().anyMatch(document ->
                    document.getStatus() == DocumentStatus.ACTIVE
                            && document.getExpiresAt() != null
                            && !document.getExpiresAt().isBefore(today)
                            && !document.getExpiresAt().isAfter(expiringThrough));
            if (expiringSoon) {
                return new DocumentAlert(EmployeeDocumentExpiryIndicator.EXPIRING_SOON, nearest);
            }
            boolean current = relevant.stream()
                    .anyMatch(document -> document.getStatus() == DocumentStatus.ACTIVE);
            return new DocumentAlert(
                    current
                            ? EmployeeDocumentExpiryIndicator.CURRENT
                            : EmployeeDocumentExpiryIndicator.NONE,
                    nearest);
        }
    }
}
