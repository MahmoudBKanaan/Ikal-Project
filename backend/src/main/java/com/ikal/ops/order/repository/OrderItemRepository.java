package com.ikal.ops.order.repository;

import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderItemStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {
    Optional<OrderItem> findByIdAndOrderIdAndDeletedAtIsNull(UUID id, UUID orderId);
    List<OrderItem> findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID orderId);
    List<OrderItem> findAllByOrderIdAndStatusAndDeletedAtIsNullOrderByCreatedAtAsc(
            UUID orderId, OrderItemStatus status);
}
