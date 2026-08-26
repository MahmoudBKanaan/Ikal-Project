package com.ikal.ops.payment.dto;

import java.util.List;

public record ManagementPaymentDetail(
        ManagementPaymentSummary payment,
        OrderPaymentAggregate orderAggregate,
        List<ManagementPaymentAction> validActions) {
    public ManagementPaymentDetail {
        validActions = List.copyOf(validActions);
    }
}
