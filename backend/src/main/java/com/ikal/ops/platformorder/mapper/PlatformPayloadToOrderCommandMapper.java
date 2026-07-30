package com.ikal.ops.platformorder.mapper;

import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;

public interface PlatformPayloadToOrderCommandMapper {
    CreateOrderCommand map(ExternalOrderCommand external);
}
