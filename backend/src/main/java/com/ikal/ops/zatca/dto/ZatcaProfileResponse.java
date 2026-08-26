package com.ikal.ops.zatca.dto;

import java.util.UUID;

public record ZatcaProfileResponse(
        UUID id,
        UUID legalEntityId,
        String environment,
        String status,
        boolean simulation,
        boolean productionApproved,
        boolean clearanceEnabled,
        boolean reportingEnabled,
        String disclaimer) {
}
