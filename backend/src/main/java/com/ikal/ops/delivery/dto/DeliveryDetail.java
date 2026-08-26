package com.ikal.ops.delivery.dto;

import java.util.List;

public record DeliveryDetail(DeliverySummary delivery, List<DeliveryHistoryResponse> history) {}
