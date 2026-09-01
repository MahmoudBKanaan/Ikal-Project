package com.ikal.ops.delivery.dto;

import com.ikal.ops.delivery.domain.CarrierVehicleType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

public record CourierCreateRequest(@NotNull UUID outletId, UUID employeeId, UUID userId,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9_-]{0,79}") String code,
        @NotBlank @Size(max = 255) String displayName,
        @NotBlank @Pattern(regexp = "^\\+[1-9][0-9]{7,14}$") String whatsappNumber,
        @NotNull CarrierVehicleType vehicleType,
        @Size(max = 50) String vehicleRegistration,
        @Size(max = 1000) String notes,
        boolean autoAssignmentEnabled,
        @Min(1) @Max(1000) int assignmentPriority,
        @Min(1) @Max(20) int maxActiveDeliveries,
        Set<UUID> eligibleZoneIds) {}
