package com.ikal.ops.customer.dto;

import java.util.UUID;

public record CustomerPushDeviceResponse(UUID id, String platform, String locale, boolean active) {
}
