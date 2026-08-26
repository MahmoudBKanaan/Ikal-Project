package com.ikal.ops.hr.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/** Assignment input used by the employee-creation orchestration contract. */
public record EmployeeAssignmentRequest(
    UUID legalEntityId,
    UUID brandId,
    UUID outletId,
    UUID departmentId,
    @NotBlank @Size(max = 255) String positionTitleEn,
    @NotBlank @Size(max = 255) String positionTitleAr,
    @NotNull LocalDate startDate,
    LocalDate endDate) {}
