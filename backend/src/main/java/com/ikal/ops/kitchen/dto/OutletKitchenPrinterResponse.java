package com.ikal.ops.kitchen.dto;

import java.time.Instant;
import java.util.UUID;

public record OutletKitchenPrinterResponse(
        UUID id,
        UUID outletId,
        String displayName,
        String host,
        int port,
        boolean enabled,
        long version,
        Instant updatedAt) { }
