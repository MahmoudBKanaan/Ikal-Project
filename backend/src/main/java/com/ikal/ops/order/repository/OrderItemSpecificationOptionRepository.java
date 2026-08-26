package com.ikal.ops.order.repository;

import com.ikal.ops.order.domain.OrderItemSpecificationOption;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemSpecificationOptionRepository
        extends JpaRepository<OrderItemSpecificationOption, UUID> {
    List<OrderItemSpecificationOption> findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(
            UUID orderItemId);
}
