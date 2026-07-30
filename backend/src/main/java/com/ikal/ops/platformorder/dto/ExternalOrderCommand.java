package com.ikal.ops.platformorder.dto;
import java.util.UUID;
public record ExternalOrderCommand(UUID salesChannelId, UUID integrationAccountId,
        String externalOrderId, String rawPayloadJson) { }
