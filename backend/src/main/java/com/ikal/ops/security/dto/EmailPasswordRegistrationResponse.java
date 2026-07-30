package com.ikal.ops.security.dto;

import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.customer.domain.CustomerStatus;
import java.util.UUID;

public record EmailPasswordRegistrationResponse(
        UUID userId,
        UUID customerId,
        UserType userType,
        CustomerStatus customerStatus,
        boolean emailVerificationRequired) {
}
