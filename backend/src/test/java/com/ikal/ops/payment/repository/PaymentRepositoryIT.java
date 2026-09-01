package com.ikal.ops.payment.repository;

import static org.assertj.core.api.Assertions.assertThatCode;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.support.BaseIntegrationTest;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackageClasses = {Payment.class, Order.class})
@EnableJpaRepositories(basePackageClasses = PaymentRepository.class)
@ContextConfiguration(classes = PaymentRepositoryIT.TestApplication.class)
class PaymentRepositoryIT extends BaseIntegrationTest {
    private static final UUID SCOPE_SENTINEL = new UUID(0L, 0L);

    private final PaymentRepository repository;

    @Autowired
    PaymentRepositoryIT(PaymentRepository repository) {
        this.repository = repository;
    }

    @Test
    void searchesOrderPaymentsWithoutAProviderFilterOnPostgres() {
        assertThatCode(() -> repository.searchManagementPayments(
                UUID.randomUUID(), UUID.randomUUID(), null, null, null, null,
                null, null, null, null, true,
                Set.of(SCOPE_SENTINEL), Set.of(SCOPE_SENTINEL),
                Set.of(SCOPE_SENTINEL), Set.of(SCOPE_SENTINEL),
                PageRequest.of(0, 20))).doesNotThrowAnyException();
    }

    @SpringBootConfiguration
    @Configuration
    static class TestApplication {
    }
}
