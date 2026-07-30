package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.CustomerRating;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRatingRepository extends JpaRepository<CustomerRating, UUID> {
    Optional<CustomerRating> findByIdAndDeletedAtIsNull(UUID id);
    List<CustomerRating> findByMenuItemIdAndDeletedAtIsNull(UUID menuItemId);
    List<CustomerRating> findByMenuItemIdAndStatusAndDeletedAtIsNull(
            UUID menuItemId, com.ikal.ops.customer.domain.RatingStatus status);
    List<CustomerRating> findByCustomerIdAndDeletedAtIsNull(UUID customerId);
    boolean existsByCustomerIdAndOrderIdAndMenuItemIdAndDeletedAtIsNull(
            UUID customerId, UUID orderId, UUID menuItemId);
    boolean existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull(
            UUID customerId, UUID orderId);
}
