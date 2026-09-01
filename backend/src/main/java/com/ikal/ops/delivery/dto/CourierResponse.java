package com.ikal.ops.delivery.dto;

import com.ikal.ops.delivery.domain.CarrierVehicleType;
import com.ikal.ops.delivery.domain.Courier;
import com.ikal.ops.delivery.domain.CourierAvailability;
import com.ikal.ops.delivery.domain.CourierStatus;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record CourierResponse(UUID id, UUID outletId, UUID employeeId, UUID userId, String code,
        String displayName, String whatsappNumber, CarrierVehicleType vehicleType,
        String vehicleRegistration, String notes, boolean autoAssignmentEnabled,
        int assignmentPriority, int maxActiveDeliveries, long activeDeliveries,
        Set<UUID> eligibleZoneIds, Instant lastAssignedAt,
        CourierStatus status, CourierAvailability availability, long version) {
    public static CourierResponse from(Courier courier) { return from(courier, Set.of(), 0); }
    public static CourierResponse from(Courier courier, Set<UUID> zones, long active) {
        return new CourierResponse(courier.getId(), courier.getOutletId(), courier.getEmployeeId(),
                courier.getUserId(), courier.getCode(), courier.getDisplayName(),
                courier.getWhatsappNumber(), courier.getVehicleType(), courier.getVehicleRegistration(),
                courier.getNotes(), courier.isAutoAssignmentEnabled(), courier.getAssignmentPriority(),
                courier.getMaxActiveDeliveries(), active, Set.copyOf(zones), courier.getLastAssignedAt(),
                courier.getStatus(), courier.getAvailability(), courier.getVersion());
    }
}
