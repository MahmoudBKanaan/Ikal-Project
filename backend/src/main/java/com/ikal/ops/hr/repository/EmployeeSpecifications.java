package com.ikal.ops.hr.repository;

import com.ikal.ops.hr.domain.DocumentStatus;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeAssignment;
import com.ikal.ops.hr.domain.EmployeeAssignmentStatus;
import com.ikal.ops.hr.domain.EmployeeDocument;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator;
import jakarta.persistence.criteria.CommonAbstractCriteria;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.data.jpa.domain.Specification;

final class EmployeeSpecifications {
    private EmployeeSpecifications() {}

    static Specification<Employee> accessible(
            UUID companyId,
            UUID legalEntityId,
            UUID brandId,
            UUID outletId,
            UUID departmentId,
            EmployeeStatus status,
            EmployeeDocumentExpiryIndicator documentExpiry,
            String normalizedQuery,
            LocalDate today,
            LocalDate expiringThrough,
            boolean companyWide,
            Collection<UUID> allowedLegalEntityIds,
            Collection<UUID> allowedBrandIds,
            Collection<UUID> allowedOutletIds,
            Collection<UUID> allowedDepartmentIds) {
        return (employee, query, criteria) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteria.equal(employee.<UUID>get("ikalCompanyId"), companyId));
            predicates.add(criteria.isNull(employee.get("deletedAt")));

            if (legalEntityId != null) {
                predicates.add(criteria.or(
                        criteria.equal(employee.<UUID>get("legalEntityId"), legalEntityId),
                        criteria.exists(activeAssignment(query, criteria, employee, companyId,
                                assignment -> criteria.equal(
                                        assignment.<UUID>get("legalEntityId"), legalEntityId)))));
            }
            if (brandId != null) {
                predicates.add(criteria.or(
                        criteria.equal(employee.<UUID>get("brandId"), brandId),
                        criteria.exists(activeAssignment(query, criteria, employee, companyId,
                                assignment -> criteria.equal(
                                        assignment.<UUID>get("brandId"), brandId)))));
            }
            if (outletId != null) {
                predicates.add(criteria.exists(activeAssignment(query, criteria, employee, companyId,
                        assignment -> criteria.equal(assignment.<UUID>get("outletId"), outletId))));
            }
            if (departmentId != null) {
                predicates.add(criteria.exists(activeAssignment(query, criteria, employee, companyId,
                        assignment -> criteria.equal(
                                assignment.<UUID>get("departmentId"), departmentId))));
            }
            if (status != null) {
                predicates.add(criteria.equal(employee.<EmployeeStatus>get("status"), status));
            }
            if (normalizedQuery != null) {
                predicates.add(criteria.like(
                        employee.get("normalizedSearchText"), "%" + normalizedQuery + "%"));
            }
            if (!companyWide) {
                Predicate assignmentScope = criteria.exists(activeAssignment(
                        query,
                        criteria,
                        employee,
                        companyId,
                        assignment -> criteria.or(
                                assignment.<UUID>get("legalEntityId").in(allowedLegalEntityIds),
                                assignment.<UUID>get("brandId").in(allowedBrandIds),
                                assignment.<UUID>get("outletId").in(allowedOutletIds),
                                assignment.<UUID>get("departmentId").in(allowedDepartmentIds))));
                predicates.add(criteria.or(
                        employee.<UUID>get("legalEntityId").in(allowedLegalEntityIds),
                        employee.<UUID>get("brandId").in(allowedBrandIds),
                        assignmentScope));
            }
            if (documentExpiry != null) {
                predicates.add(documentExpiryPredicate(
                        documentExpiry,
                        query,
                        criteria,
                        employee,
                        companyId,
                        today,
                        expiringThrough));
            }
            return criteria.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Subquery<Integer> activeAssignment(
            CommonAbstractCriteria query,
            CriteriaBuilder criteria,
            Root<Employee> employee,
            UUID companyId,
            Function<Root<EmployeeAssignment>, Predicate> filter) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<EmployeeAssignment> assignment = subquery.from(EmployeeAssignment.class);
        subquery.select(criteria.literal(1));
        subquery.where(
                criteria.equal(assignment.<UUID>get("employeeId"), employee.<UUID>get("id")),
                criteria.equal(assignment.<UUID>get("ikalCompanyId"), companyId),
                criteria.isNull(assignment.get("deletedAt")),
                criteria.equal(assignment.<EmployeeAssignmentStatus>get("status"),
                        EmployeeAssignmentStatus.ACTIVE),
                filter.apply(assignment));
        return subquery;
    }

    private static Predicate documentExpiryPredicate(
            EmployeeDocumentExpiryIndicator indicator,
            CommonAbstractCriteria query,
            CriteriaBuilder criteria,
            Root<Employee> employee,
            UUID companyId,
            LocalDate today,
            LocalDate expiringThrough) {
        Predicate expired = criteria.exists(document(query, criteria, employee, companyId,
                value -> criteria.or(
                        criteria.equal(value.<DocumentStatus>get("status"), DocumentStatus.EXPIRED),
                        criteria.and(
                                criteria.equal(value.<DocumentStatus>get("status"), DocumentStatus.ACTIVE),
                                criteria.lessThan(value.get("expiresAt"), today)))));
        if (indicator == EmployeeDocumentExpiryIndicator.EXPIRED) return expired;

        Predicate expiringSoon = criteria.exists(document(query, criteria, employee, companyId,
                value -> criteria.and(
                        criteria.equal(value.<DocumentStatus>get("status"), DocumentStatus.ACTIVE),
                        criteria.between(value.get("expiresAt"), today, expiringThrough))));
        if (indicator == EmployeeDocumentExpiryIndicator.EXPIRING_SOON) {
            return criteria.and(criteria.not(expired), expiringSoon);
        }

        Predicate active = criteria.exists(document(query, criteria, employee, companyId,
                value -> criteria.equal(value.<DocumentStatus>get("status"), DocumentStatus.ACTIVE)));
        Predicate alert = criteria.exists(document(query, criteria, employee, companyId,
                value -> criteria.or(
                        criteria.equal(value.<DocumentStatus>get("status"), DocumentStatus.EXPIRED),
                        criteria.and(
                                criteria.equal(value.<DocumentStatus>get("status"), DocumentStatus.ACTIVE),
                                criteria.lessThanOrEqualTo(value.get("expiresAt"), expiringThrough)))));
        if (indicator == EmployeeDocumentExpiryIndicator.CURRENT) {
            return criteria.and(active, criteria.not(alert));
        }

        Predicate anyRelevant = criteria.exists(document(query, criteria, employee, companyId,
                value -> criteria.notEqual(value.<DocumentStatus>get("status"), DocumentStatus.REVOKED)));
        return criteria.not(anyRelevant);
    }

    private static Subquery<Integer> document(
            CommonAbstractCriteria query,
            CriteriaBuilder criteria,
            Root<Employee> employee,
            UUID companyId,
            Function<Root<EmployeeDocument>, Predicate> filter) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<EmployeeDocument> document = subquery.from(EmployeeDocument.class);
        subquery.select(criteria.literal(1));
        subquery.where(
                criteria.equal(document.<UUID>get("employeeId"), employee.<UUID>get("id")),
                criteria.equal(document.<UUID>get("ikalCompanyId"), companyId),
                criteria.isNull(document.get("deletedAt")),
                filter.apply(document));
        return subquery;
    }
}
