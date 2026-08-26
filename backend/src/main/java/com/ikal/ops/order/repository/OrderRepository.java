package com.ikal.ops.order.repository;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    @Query("""
            select o.status, count(o)
            from Order o
            where o.ikalCompanyId = :companyId
              and o.deletedAt is null
              and (:legalEntityId is null or o.legalEntityId = :legalEntityId)
              and (:brandId is null or o.brandId = :brandId)
              and (:outletId is null or o.outletId = :outletId)
              and (:kitchenId is null or exists (select item.id from OrderItem item
                   where item.orderId = o.id and item.kitchenId = :kitchenId and item.deletedAt is null))
              and (:broadAccess = true
                   or o.legalEntityId in :allowedLegalEntityIds
                   or o.brandId in :allowedBrandIds
                   or o.outletId in :allowedOutletIds
                   or exists (select scopedItem.id from OrderItem scopedItem
                       where scopedItem.orderId = o.id and scopedItem.kitchenId in :allowedKitchenIds
                         and scopedItem.deletedAt is null))
            group by o.status
            """)
    List<Object[]> countDashboardByStatus(
            @Param("companyId") UUID companyId,
            @Param("legalEntityId") UUID legalEntityId,
            @Param("brandId") UUID brandId,
            @Param("outletId") UUID outletId,
            @Param("kitchenId") UUID kitchenId,
            @Param("broadAccess") boolean broadAccess,
            @Param("allowedLegalEntityIds") java.util.Set<UUID> allowedLegalEntityIds,
            @Param("allowedBrandIds") java.util.Set<UUID> allowedBrandIds,
            @Param("allowedOutletIds") java.util.Set<UUID> allowedOutletIds,
            @Param("allowedKitchenIds") java.util.Set<UUID> allowedKitchenIds);

    @Query("""
            select o from Order o
            where o.ikalCompanyId = :companyId
              and o.deletedAt is null
              and (:legalEntityId is null or o.legalEntityId = :legalEntityId)
              and (:brandId is null or o.brandId = :brandId)
              and (:outletId is null or o.outletId = :outletId)
              and (:kitchenId is null or exists (select item.id from OrderItem item
                   where item.orderId = o.id and item.kitchenId = :kitchenId and item.deletedAt is null))
              and (:customerId is null or o.customerId = :customerId)
              and (:salesChannelId is null or o.salesChannelId = :salesChannelId)
              and o.status = coalesce(:status, o.status)
              and (:operationalOnly = false or o.status in (
                   com.ikal.ops.order.domain.OrderStatus.PLACED,
                   com.ikal.ops.order.domain.OrderStatus.ACCEPTED,
                   com.ikal.ops.order.domain.OrderStatus.SENT_TO_KITCHEN,
                   com.ikal.ops.order.domain.OrderStatus.PREPARING,
                   com.ikal.ops.order.domain.OrderStatus.READY,
                   com.ikal.ops.order.domain.OrderStatus.OUT_FOR_DELIVERY))
              and o.orderType = coalesce(:orderType, o.orderType)
              and o.placedAt >= coalesce(:placedFrom, o.placedAt)
              and o.placedAt <= coalesce(:placedTo, o.placedAt)
              and (:broadAccess = true
                   or o.legalEntityId in :allowedLegalEntityIds
                   or o.brandId in :allowedBrandIds
                   or o.outletId in :allowedOutletIds
                   or exists (select scopedItem.id from OrderItem scopedItem
                       where scopedItem.orderId = o.id and scopedItem.kitchenId in :allowedKitchenIds
                         and scopedItem.deletedAt is null))
            order by o.createdAt desc, o.id desc
            """)
    Page<Order> searchManagementOrders(
            @Param("companyId") UUID companyId,
            @Param("legalEntityId") UUID legalEntityId,
            @Param("brandId") UUID brandId,
            @Param("outletId") UUID outletId,
            @Param("kitchenId") UUID kitchenId,
            @Param("customerId") UUID customerId,
            @Param("salesChannelId") UUID salesChannelId,
            @Param("status") OrderStatus status,
            @Param("operationalOnly") boolean operationalOnly,
            @Param("orderType") com.ikal.ops.order.domain.OrderType orderType,
            @Param("placedFrom") java.time.Instant placedFrom,
            @Param("placedTo") java.time.Instant placedTo,
            @Param("broadAccess") boolean broadAccess,
            @Param("allowedLegalEntityIds") java.util.Set<UUID> allowedLegalEntityIds,
            @Param("allowedBrandIds") java.util.Set<UUID> allowedBrandIds,
            @Param("allowedOutletIds") java.util.Set<UUID> allowedOutletIds,
            @Param("allowedKitchenIds") java.util.Set<UUID> allowedKitchenIds,
            Pageable pageable);

    @Query("""
            select o from Order o
            left join com.ikal.ops.customer.domain.Customer customer
              on customer.id = o.customerId
             and customer.ikalCompanyId = o.ikalCompanyId
             and customer.deletedAt is null
            where o.ikalCompanyId = :companyId
              and o.deletedAt is null
              and (:legalEntityId is null or o.legalEntityId = :legalEntityId)
              and (:brandId is null or o.brandId = :brandId)
              and (:outletId is null or o.outletId = :outletId)
              and (:kitchenId is null or exists (select item.id from OrderItem item
                   where item.orderId = o.id and item.kitchenId = :kitchenId and item.deletedAt is null))
              and (:customerId is null or o.customerId = :customerId)
              and (:salesChannelId is null or o.salesChannelId = :salesChannelId)
              and o.status = coalesce(:status, o.status)
              and (:operationalOnly = false or o.status in (
                   com.ikal.ops.order.domain.OrderStatus.PLACED,
                   com.ikal.ops.order.domain.OrderStatus.ACCEPTED,
                   com.ikal.ops.order.domain.OrderStatus.SENT_TO_KITCHEN,
                   com.ikal.ops.order.domain.OrderStatus.PREPARING,
                   com.ikal.ops.order.domain.OrderStatus.READY,
                   com.ikal.ops.order.domain.OrderStatus.OUT_FOR_DELIVERY))
              and o.orderType = coalesce(:orderType, o.orderType)
              and o.placedAt >= coalesce(:placedFrom, o.placedAt)
              and o.placedAt <= coalesce(:placedTo, o.placedAt)
              and (customer.normalizedSearchText like concat('%', :normalizedNameQuery, '%')
                   or customer.normalizedPhoneSearchText like concat('%', :normalizedPhoneQuery, '%')
                   or o.normalizedGuestNameSearchText like concat('%', :normalizedNameQuery, '%')
                   or o.normalizedGuestPhoneSearchText like concat('%', :normalizedPhoneQuery, '%'))
              and (:broadAccess = true
                   or o.legalEntityId in :allowedLegalEntityIds
                   or o.brandId in :allowedBrandIds
                   or o.outletId in :allowedOutletIds
                   or exists (select scopedItem.id from OrderItem scopedItem
                       where scopedItem.orderId = o.id and scopedItem.kitchenId in :allowedKitchenIds
                         and scopedItem.deletedAt is null))
            order by o.createdAt desc, o.id desc
            """)
    Page<Order> searchManagementOrdersByCustomer(
            @Param("companyId") UUID companyId,
            @Param("legalEntityId") UUID legalEntityId,
            @Param("brandId") UUID brandId,
            @Param("outletId") UUID outletId,
            @Param("kitchenId") UUID kitchenId,
            @Param("customerId") UUID customerId,
            @Param("salesChannelId") UUID salesChannelId,
            @Param("status") OrderStatus status,
            @Param("operationalOnly") boolean operationalOnly,
            @Param("orderType") com.ikal.ops.order.domain.OrderType orderType,
            @Param("placedFrom") java.time.Instant placedFrom,
            @Param("placedTo") java.time.Instant placedTo,
            @Param("normalizedNameQuery") String normalizedNameQuery,
            @Param("normalizedPhoneQuery") String normalizedPhoneQuery,
            @Param("broadAccess") boolean broadAccess,
            @Param("allowedLegalEntityIds") java.util.Set<UUID> allowedLegalEntityIds,
            @Param("allowedBrandIds") java.util.Set<UUID> allowedBrandIds,
            @Param("allowedOutletIds") java.util.Set<UUID> allowedOutletIds,
            @Param("allowedKitchenIds") java.util.Set<UUID> allowedKitchenIds,
            Pageable pageable);

    Optional<Order> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID ikalCompanyId);
    Optional<Order> findByIdAndBrandIdAndDeletedAtIsNull(UUID id, UUID brandId);
    List<Order> findAllByBrandIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID brandId, OrderStatus status);
    List<Order> findAllByLegalEntityIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID legalEntityId);
    List<Order> findAllByOutletIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID outletId, OrderStatus status);
    List<Order> findAllByKitchenIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID kitchenId, OrderStatus status);
    List<Order> findAllBySalesChannelIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID salesChannelId, OrderStatus status);
    List<Order> findAllByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID customerId);
    List<Order> findAllByIdInAndIkalCompanyIdAndDeletedAtIsNull(
            java.util.Collection<UUID> ids, UUID ikalCompanyId);
}
