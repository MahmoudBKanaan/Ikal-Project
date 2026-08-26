package com.ikal.ops.delivery.dto;

import com.ikal.ops.delivery.domain.CourierAvailability;
import com.ikal.ops.delivery.domain.CourierStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CourierUpdateRequest(@NotNull UUID outletId,
        @NotBlank @Size(max = 255) String displayName,
        @NotNull CourierStatus status, @NotNull CourierAvailability availability) {}
