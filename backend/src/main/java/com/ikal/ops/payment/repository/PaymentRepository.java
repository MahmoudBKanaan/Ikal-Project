package com.ikal.ops.payment.repository;

import com.ikal.ops.payment.domain.Payment;
import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByIdAndIkalCompanyIdAndDeletedAtIsNull(
            UUID id, UUID ikalCompanyId);
    List<Payment> findAllByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAsc(
            UUID orderId, UUID ikalCompanyId);
    Optional<Payment> findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID orderId, UUID ikalCompanyId);

    @Query("""
            select payment from Payment payment
            where payment.orderId in :orderIds
              and payment.ikalCompanyId = :companyId
              and payment.deletedAt is null
            order by payment.createdAt desc, payment.id desc
            """)
    List<Payment> findLatestCandidatesForOrders(
            @Param("orderIds") Collection<UUID> orderIds,
            @Param("companyId") UUID companyId);

    Optional<Payment> findByProviderAndProviderPaymentIdAndDeletedAtIsNull(
            String provider, String providerPaymentId);

    @Query("""
            select payment from Payment payment
            join com.ikal.ops.order.domain.Order order on order.id = payment.orderId
            where payment.ikalCompanyId = :companyId
              and payment.deletedAt is null
              and order.ikalCompanyId = :companyId
              and order.deletedAt is null
              and (:orderId is null or payment.orderId = :orderId)
              and (:legalEntityId is null or order.legalEntityId = :legalEntityId)
              and (:brandId is null or order.brandId = :brandId)
              and (:outletId is null or order.outletId = :outletId)
              and (:kitchenId is null or order.kitchenId = :kitchenId)
              and payment.status = coalesce(:status, payment.status)
              and (:provider is null or upper(payment.provider) = upper(:provider))
              and payment.createdAt >= coalesce(:createdFrom, payment.createdAt)
              and payment.createdAt <= coalesce(:createdTo, payment.createdAt)
              and (:broadAccess = true
                   or order.legalEntityId in :allowedLegalEntityIds
                   or order.brandId in :allowedBrandIds
                   or order.outletId in :allowedOutletIds
                   or order.kitchenId in :allowedKitchenIds)
            order by payment.createdAt desc, payment.id desc
            """)
    Page<Payment> searchManagementPayments(
            @Param("companyId") UUID companyId,
            @Param("orderId") UUID orderId,
            @Param("legalEntityId") UUID legalEntityId,
            @Param("brandId") UUID brandId,
            @Param("outletId") UUID outletId,
            @Param("kitchenId") UUID kitchenId,
            @Param("status") com.ikal.ops.payment.domain.PaymentStatus status,
            @Param("provider") String provider,
            @Param("createdFrom") java.time.Instant createdFrom,
            @Param("createdTo") java.time.Instant createdTo,
            @Param("broadAccess") boolean broadAccess,
            @Param("allowedLegalEntityIds") java.util.Set<UUID> allowedLegalEntityIds,
            @Param("allowedBrandIds") java.util.Set<UUID> allowedBrandIds,
            @Param("allowedOutletIds") java.util.Set<UUID> allowedOutletIds,
            @Param("allowedKitchenIds") java.util.Set<UUID> allowedKitchenIds,
            Pageable pageable);
}
