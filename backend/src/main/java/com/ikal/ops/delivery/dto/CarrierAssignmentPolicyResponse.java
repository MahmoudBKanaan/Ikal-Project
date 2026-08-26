package com.ikal.ops.delivery.dto;

import com.ikal.ops.delivery.domain.CarrierAssignmentPolicy;
import com.ikal.ops.delivery.domain.CarrierAssignmentStrategy;
import java.util.UUID;

public record CarrierAssignmentPolicyResponse(
        UUID id,
        UUID outletId,
        boolean autoAssignmentEnabled,
        CarrierAssignmentStrategy selectionStrategy,
        boolean whatsappEnabled,
        String messageLocale,
        long version) {
    public static CarrierAssignmentPolicyResponse from(CarrierAssignmentPolicy value) {
        return new CarrierAssignmentPolicyResponse(value.getId(), value.getOutletId(),
                value.isAutoAssignmentEnabled(), value.getSelectionStrategy(),
                value.isWhatsappEnabled(), value.getMessageLocale(),
                value.getVersion() == null ? 0 : value.getVersion());
    }
}
