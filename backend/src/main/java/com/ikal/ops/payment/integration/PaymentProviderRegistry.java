package com.ikal.ops.payment.integration;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class PaymentProviderRegistry {
    private final Map<String, PaymentProvider> providers;

    public PaymentProviderRegistry(List<PaymentProvider> providers) {
        Map<String, PaymentProvider> indexed = new LinkedHashMap<>();
        for (PaymentProvider provider : List.copyOf(providers)) {
            PaymentProvider value = Objects.requireNonNull(provider, "paymentProvider is required");
            String code = normalize(value.providerCode());
            if (indexed.putIfAbsent(code, value) != null) {
                throw new IllegalStateException("duplicate payment provider code: " + code);
            }
        }
        this.providers = Map.copyOf(indexed);
    }

    public PaymentProvider require(String providerCode) {
        PaymentProvider provider = providers.get(normalize(providerCode));
        if (provider == null) throw new IllegalArgumentException("payment provider is unavailable");
        return provider;
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("providerCode is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z][A-Z0-9_]{1,49}")) {
            throw new IllegalArgumentException("providerCode is invalid");
        }
        return normalized;
    }
}
