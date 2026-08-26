package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.CustomerRating;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRatingRepository extends JpaRepository<CustomerRating, UUID> {
    Optional<CustomerRating> findByIdAndDeletedAtIsNull(UUID id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select rating from CustomerRating rating where rating.id = :id and rating.deletedAt is null")
    Optional<CustomerRating> findForUpdateById(@Param("id") UUID id);

    @Query("""
            select rating from CustomerRating rating
            join com.ikal.ops.order.domain.Order orders on orders.id = rating.orderId
            where orders.ikalCompanyId = :companyId
              and orders.deletedAt is null and rating.deletedAt is null
              and (:customerId is null or rating.customerId = :customerId)
              and (:orderId is null or rating.orderId = :orderId)
              and (:menuItemId is null or rating.menuItemId = :menuItemId)
              and (:brandId is null or orders.brandId = :brandId)
              and (:outletId is null or orders.outletId = :outletId)
              and (:kitchenId is null or orders.kitchenId = :kitchenId)
              and rating.status = coalesce(:status, rating.status)
              and (:score is null or rating.rating = :score)
              and (:reportedOnly = false or exists (
                    select report.id from com.ikal.ops.rating.domain.RatingReport report
                    where report.ratingId = rating.id and report.status = com.ikal.ops.rating.domain.RatingReportStatus.OPEN
                      and report.deletedAt is null))
              and (:broadAccess = true or orders.brandId in :allowedBrandIds
                   or orders.outletId in :allowedOutletIds or orders.kitchenId in :allowedKitchenIds)
            order by rating.createdAt desc, rating.id desc
            """)
    Page<CustomerRating> searchForModeration(
            @Param("companyId") UUID companyId, @Param("customerId") UUID customerId,
            @Param("orderId") UUID orderId, @Param("menuItemId") UUID menuItemId,
            @Param("brandId") UUID brandId, @Param("outletId") UUID outletId,
            @Param("kitchenId") UUID kitchenId,
            @Param("status") com.ikal.ops.customer.domain.RatingStatus status,
            @Param("score") Integer score, @Param("reportedOnly") boolean reportedOnly,
            @Param("broadAccess") boolean broadAccess,
            @Param("allowedBrandIds") java.util.Set<UUID> allowedBrandIds,
            @Param("allowedOutletIds") java.util.Set<UUID> allowedOutletIds,
            @Param("allowedKitchenIds") java.util.Set<UUID> allowedKitchenIds,
            Pageable pageable);
    List<CustomerRating> findByMenuItemIdAndDeletedAtIsNull(UUID menuItemId);
    List<CustomerRating> findByMenuItemIdAndStatusAndDeletedAtIsNull(
            UUID menuItemId, com.ikal.ops.customer.domain.RatingStatus status);
    List<CustomerRating> findByMenuItemIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID menuItemId, com.ikal.ops.customer.domain.RatingStatus status);
    List<CustomerRating> findByCustomerIdAndDeletedAtIsNull(UUID customerId);
    boolean existsByCustomerIdAndOrderIdAndMenuItemIdAndDeletedAtIsNull(
            UUID customerId, UUID orderId, UUID menuItemId);
    boolean existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull(
            UUID customerId, UUID orderId);
}
