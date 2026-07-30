package com.ikal.ops.hr.dto;

import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.service.EmployeeSensitiveFieldMasker;
import java.time.LocalDate;
import java.util.UUID;

/** Permissioned management projection of employee PII. */
public record EmployeeResponse(
        UUID id,
        UUID legalEntityId,
        UUID brandId,
        String employeeNumber,
        String fullNameEn,
        String fullNameAr,
        String phone,
        String email,
        LocalDate hireDate,
        EmployeeStatus status) {

    public EmployeeResponse maskedSensitiveFields() {
        return new EmployeeResponse(id, legalEntityId, brandId, employeeNumber,
                fullNameEn, fullNameAr, EmployeeSensitiveFieldMasker.maskPhone(phone),
                EmployeeSensitiveFieldMasker.maskEmail(email), hireDate, status);
    }

    @Override
    public String toString() {
        return "EmployeeResponse[id=" + id + ", legalEntityId=" + legalEntityId
                + ", brandId=" + brandId + ", employeeNumber=" + employeeNumber
                + ", fullNameEn=[REDACTED], fullNameAr=[REDACTED], phone=[REDACTED], "
                + "email=[REDACTED], hireDate=" + hireDate + ", status=" + status + "]";
    }
}
