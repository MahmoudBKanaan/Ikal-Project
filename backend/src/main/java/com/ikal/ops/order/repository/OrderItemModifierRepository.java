package com.ikal.ops.order.repository;

import com.ikal.ops.order.domain.OrderItemModifier;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemModifierRepository extends JpaRepository<OrderItemModifier, UUID> {
    Optional<OrderItemModifier> findByIdAndOrderItemIdAndDeletedAtIsNull(
            UUID id, UUID orderItemId);
    List<OrderItemModifier> findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(
            UUID orderItemId);
    boolean existsByOrderItemIdAndModifierIdAndDeletedAtIsNull(UUID orderItemId, UUID modifierId);
}
