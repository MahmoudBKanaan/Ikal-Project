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
import org.springframework.data.jpa.repository.Query;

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

    @Test
    void optionalProviderFilterNeverAppliesUpperToAnUntypedNullParameter() throws Exception {
        Query query = PaymentRepository.class.getMethod(
                "searchManagementPayments", UUID.class, UUID.class, UUID.class,
                UUID.class, UUID.class, UUID.class,
                com.ikal.ops.payment.domain.PaymentStatus.class, String.class,
                java.time.Instant.class, java.time.Instant.class, boolean.class,
                java.util.Set.class, java.util.Set.class, java.util.Set.class,
                java.util.Set.class, org.springframework.data.domain.Pageable.class)
                .getAnnotation(Query.class);

        assertThat(query).isNotNull();
        assertThat(query.value())
                .contains("upper(payment.provider) = :provider")
                .doesNotContain("upper(:provider)");
    }
}
