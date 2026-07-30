package com.ikal.ops.payment.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PaymentProviderRegistryTest {
    @Mock private PaymentProvider provider;
    @Mock private PaymentProvider duplicate;

    @Test
    void resolvesProviderByNormalizedCode() {
        when(provider.providerCode()).thenReturn("MOYASAR");
        PaymentProviderRegistry registry = new PaymentProviderRegistry(List.of(provider));

        assertThat(registry.require(" moyasar ")).isSameAs(provider);
    }

    @Test
    void rejectsUnknownAndDuplicateProviderCodes() {
        when(provider.providerCode()).thenReturn("MOYASAR");
        PaymentProviderRegistry registry = new PaymentProviderRegistry(List.of(provider));
        assertThatThrownBy(() -> registry.require("OTHER"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("payment provider is unavailable");

        when(duplicate.providerCode()).thenReturn("moyasar");
        assertThatThrownBy(() -> new PaymentProviderRegistry(List.of(provider, duplicate)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("duplicate payment provider code: MOYASAR");
    }
}
