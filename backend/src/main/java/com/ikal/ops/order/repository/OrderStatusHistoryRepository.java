package com.ikal.ops.order.repository;

import com.ikal.ops.order.domain.OrderStatusHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.RepositoryDefinition;

@RepositoryDefinition(domainClass=OrderStatusHistory.class,idClass=UUID.class)
public interface OrderStatusHistoryRepository {
    OrderStatusHistory save(OrderStatusHistory history);
    List<OrderStatusHistory> findAllByOrderIdOrderByChangedAtAsc(UUID orderId);
}
