package com.ikal.ops.payment.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.payment.domain.Payment;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class PaymentRepositoryTest {
    @Test
    void exposesTenantAndSoftDeleteAwarePaymentQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(PaymentRepository.class);
        assertThat(PaymentRepository.class.getMethod(
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull", UUID.class, UUID.class)
                .getReturnType()).isEqualTo(Optional.class);
        assertThat(PaymentRepository.class.getMethod(
                "findAllByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAsc",
                UUID.class, UUID.class).getReturnType()).isEqualTo(List.class);
        assertThat(PaymentRepository.class.getMethod(
                "findLatestCandidatesForOrders", Collection.class, UUID.class)
                .getReturnType()).isEqualTo(List.class);
        assertThat(PaymentRepository.class.getMethod(
                "findByProviderAndProviderPaymentIdAndDeletedAtIsNull",
                String.class, String.class).getReturnType()).isEqualTo(Optional.class);
        assertThat(Payment.class.getAnnotation(jakarta.persistence.Entity.class)).isNotNull();
    }
}
