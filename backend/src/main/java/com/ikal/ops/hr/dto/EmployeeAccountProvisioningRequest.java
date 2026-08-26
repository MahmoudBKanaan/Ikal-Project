package com.ikal.ops.hr.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Account provisioning input. Temporary passwords are generated server-side and never returned. */
public record EmployeeAccountProvisioningRequest(
        @NotBlank @Email @Size(max = 255) String email) {}
