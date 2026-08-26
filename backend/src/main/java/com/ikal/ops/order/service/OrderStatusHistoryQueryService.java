package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Permissioned read boundary for an order's immutable status history. */
@Service
public class OrderStatusHistoryQueryService {
    private final OrderStatusHistoryRepository history;
    private final ManagementOrderDetailService details;

    public OrderStatusHistoryQueryService(
            OrderStatusHistoryRepository history, ManagementOrderDetailService details) {
        this.history = Objects.requireNonNull(history, "history is required");
        this.details = Objects.requireNonNull(details, "details is required");
    }

    @Transactional(readOnly = true)
    public List<OrderStatusHistory> list(UUID orderId, CurrentUser user) {
        details.getOrder(orderId, user);
        return history.findAllByOrderIdOrderByChangedAtAsc(orderId);
    }
}
