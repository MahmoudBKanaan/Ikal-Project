package com.ikal.ops.security.dto;

import java.util.UUID;

/** Safe customer authentication result; contains no credential or token material. */
public record CustomerLoginResponse(
        UUID userId,
        UUID customerId,
        UUID ikalCompanyId,
        boolean passwordResetRequired) {
}
