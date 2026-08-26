package com.ikal.ops.delivery.dto;

import com.ikal.ops.delivery.domain.Courier;
import com.ikal.ops.delivery.domain.CourierAvailability;
import com.ikal.ops.delivery.domain.CourierStatus;
import java.util.UUID;

public record CourierResponse(UUID id, UUID outletId, UUID employeeId, UUID userId, String code,
        String displayName, CourierStatus status, CourierAvailability availability, long version) {
    public static CourierResponse from(Courier courier) {
        return new CourierResponse(courier.getId(), courier.getOutletId(), courier.getEmployeeId(),
                courier.getUserId(), courier.getCode(), courier.getDisplayName(), courier.getStatus(),
                courier.getAvailability(), courier.getVersion());
    }
}
