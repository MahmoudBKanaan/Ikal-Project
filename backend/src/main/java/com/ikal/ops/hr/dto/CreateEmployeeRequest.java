package com.ikal.ops.hr.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/** Management command; company and initial status are server owned. */
public record CreateEmployeeRequest(
        UUID legalEntityId,
        UUID brandId,
        @NotBlank @Size(max = 100) String employeeNumber,
        @NotBlank @Size(max = 255) String fullNameEn,
        @NotBlank @Size(max = 255) String fullNameAr,
        @NotBlank @Size(max = 50) String phone,
        @Email @Size(max = 255) String email,
        @NotNull LocalDate hireDate) {
}
