package com.ikal.ops.security.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import com.ikal.ops.security.domain.RoleStatus;
import jakarta.validation.constraints.Size;

/** Mutable role metadata; the stable role code and owning company cannot be changed. */
public record UpdateRoleRequest(
        @Size(max = 255) @NoControlCharacters String nameEn,
        @Size(max = 255) @NoControlCharacters String nameAr,
        RoleStatus status,
        @Size(max = 255) @NoControlCharacters String statusReason) {
}
