package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.CustomerComment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerCommentRepository extends JpaRepository<CustomerComment, UUID> {
    Optional<CustomerComment> findByIdAndDeletedAtIsNull(UUID id);
    List<CustomerComment> findByMenuItemIdAndStatusAndDeletedAtIsNull(
            UUID menuItemId, com.ikal.ops.customer.domain.CommentStatus status);
    List<CustomerComment> findByOrderIdAndDeletedAtIsNull(UUID orderId);
    List<CustomerComment> findByCustomerIdAndDeletedAtIsNull(UUID customerId);
}
