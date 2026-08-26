package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.CustomerPaymentCardBrand;
import com.ikal.ops.customer.domain.CustomerPaymentMethod;
import com.ikal.ops.customer.repository.CustomerPaymentMethodRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.integration.ProviderPaymentVerification;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class DefaultCustomerPaymentMethodRegistrar implements CustomerPaymentMethodRegistrar {
    private final CustomerPaymentMethodRepository repository;

    public DefaultCustomerPaymentMethodRegistrar(CustomerPaymentMethodRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public void registerVerified(Payment payment, Order order,
            ProviderPaymentVerification verification, UUID actorId) {
        Objects.requireNonNull(payment);
        Objects.requireNonNull(order);
        Objects.requireNonNull(verification);
        if (verification.status() != PaymentStatus.CAPTURED
                || order.getCustomerId() == null
                || verification.providerPaymentMethodId() == null
                || (payment.getMethod() != PaymentMethod.CARD
                        && payment.getMethod() != PaymentMethod.MADA)) {
            return;
        }
        String provider = payment.getProvider().trim().toUpperCase(Locale.ROOT);
        repository.findByProviderAndProviderPaymentMethodIdAndDeletedAtIsNull(
                        provider, verification.providerPaymentMethodId())
                .ifPresentOrElse(existing -> {
                    if (!existing.belongsToCustomer(order.getCustomerId())
                            || !existing.belongsToIkalCompany(payment.getIkalCompanyId())) {
                        throw new IllegalStateException(
                                "provider payment method is already owned by another customer");
                    }
                }, () -> {
                    boolean first = repository
                            .findByCustomerIdAndDefaultMethodTrueAndDeletedAtIsNull(
                                    order.getCustomerId()).isEmpty();
                    CustomerPaymentMethod saved = new CustomerPaymentMethod(
                            payment.getIkalCompanyId(), order.getCustomerId(), provider,
                            verification.providerPaymentMethodId(), payment.getMethod(),
                            brand(verification.cardBrand()), verification.lastFour(),
                            verification.expiryMonth(), verification.expiryYear(), first);
                    saved.markCreated(actorId);
                    repository.save(saved);
                });
    }

    private static CustomerPaymentCardBrand brand(String value) {
        if (value == null) return CustomerPaymentCardBrand.OTHER;
        try {
            return CustomerPaymentCardBrand.valueOf(
                    value.trim().toUpperCase(Locale.ROOT).replace(" ", ""));
        } catch (IllegalArgumentException ignored) {
            return CustomerPaymentCardBrand.OTHER;
        }
    }
}
