package com.ikal.ops.security.dto;

import com.ikal.ops.security.domain.UserStatus;

public record UpdateUserRequest(
        String displayName,
        String phone,
        UserStatus status,
        Boolean mfaEnabled
) {
}
