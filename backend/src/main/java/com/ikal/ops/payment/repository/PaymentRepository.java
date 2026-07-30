package com.ikal.ops.payment.repository;

import com.ikal.ops.payment.domain.Payment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByIdAndIkalCompanyIdAndDeletedAtIsNull(
            UUID id, UUID ikalCompanyId);
    List<Payment> findAllByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAsc(
            UUID orderId, UUID ikalCompanyId);
    Optional<Payment> findByProviderAndProviderPaymentIdAndDeletedAtIsNull(
            String provider, String providerPaymentId);
}
