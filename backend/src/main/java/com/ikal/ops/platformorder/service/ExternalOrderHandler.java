package com.ikal.ops.platformorder.service;
import com.ikal.ops.order.dto.CreateOrderCommand;
import java.util.UUID;
@FunctionalInterface public interface ExternalOrderHandler { UUID createOrder(CreateOrderCommand command); }
