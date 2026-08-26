package com.ikal.ops.hr.dto;

import com.ikal.ops.hr.domain.EmployeeStatus;
import java.time.LocalDate;
import java.util.UUID;

/** Data-minimized employee search row; contact PII is reserved for detail access. */
public record EmployeeSummary(
        UUID id,
        UUID legalEntityId,
        UUID departmentId,
        UUID brandId,
        UUID outletId,
        String employeeNumber,
        String fullNameEn,
        String fullNameAr,
        LocalDate hireDate,
        EmployeeStatus status,
        EmployeeDocumentExpiryIndicator documentExpiryIndicator,
        LocalDate nearestDocumentExpiryDate) {
}
