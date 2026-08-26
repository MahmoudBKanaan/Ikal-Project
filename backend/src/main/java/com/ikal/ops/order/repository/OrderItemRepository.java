package com.ikal.ops.order.repository;

import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderItemStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {
    Optional<OrderItem> findByIdAndOrderIdAndDeletedAtIsNull(UUID id, UUID orderId);
    List<OrderItem> findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID orderId);
    List<OrderItem> findAllByOrderIdAndStatusAndDeletedAtIsNullOrderByCreatedAtAsc(
            UUID orderId, OrderItemStatus status);

    @Query("""
            select distinct item.kitchenId from OrderItem item
            where item.orderId = :orderId and item.deletedAt is null
            order by item.kitchenId
            """)
    List<UUID> findDistinctKitchenIdsByOrderId(@Param("orderId") UUID orderId);
}
