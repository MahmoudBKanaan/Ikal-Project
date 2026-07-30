package com.ikal.ops.hr.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/** Full mutable-profile update; company, employee number and status are intentionally absent. */
public record UpdateEmployeeRequest(
        UUID legalEntityId,
        UUID brandId,
        @NotBlank @Size(max = 255) String fullNameEn,
        @NotBlank @Size(max = 255) String fullNameAr,
        @NotBlank @Size(max = 50) String phone,
        @Email @Size(max = 255) String email,
        @NotNull LocalDate hireDate) {
}
