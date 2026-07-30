package com.ikal.ops.common.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for SAR-first currency utilities.
 *
 * <p><strong>Add currency validation for SAR-first behavior.</strong>
 */
@Tag("unit")
class CurrenciesTest {

    @Test
    void defaultCurrency_isSar() {
        assertThat(Currencies.defaultCurrency()).isEqualTo("SAR");
        assertThat(CurrencyCodes.DEFAULT).isEqualTo(CurrencyCodes.SAR);
        assertThat(MoneyConstants.DEFAULT_CURRENCY).isEqualTo("SAR");
        assertThat(CurrencyCodes.SAR_FIRST_SUPPORTED).containsExactly("SAR");
    }

    @Test
    void resolve_defaultsBlankToSar() {
        assertThat(Currencies.resolve(null)).isEqualTo("SAR");
        assertThat(Currencies.resolve("")).isEqualTo("SAR");
        assertThat(Currencies.resolve("  ")).isEqualTo("SAR");
        assertThat(Currencies.resolve("sar")).isEqualTo("SAR");
    }

    @Test
    void resolve_acceptsValidIsoAndNormalizes() {
        assertThat(Currencies.resolve("usd")).isEqualTo("USD");
        assertThat(Currencies.requireValidIso(" eur ")).isEqualTo("EUR");
    }

    @Test
    void resolve_rejectsInvalidCodes() {
        assertThatThrownBy(() -> Currencies.resolve("US"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("3-letter");
        assertThatThrownBy(() -> Currencies.resolve("ZZZ"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ISO 4217");
        assertThatThrownBy(() -> Currencies.resolve("12$"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void resolveSarFirst_allowsOnlySar() {
        assertThat(Currencies.resolveSarFirst(null)).isEqualTo("SAR");
        assertThat(Currencies.resolveSarFirst("SAR")).isEqualTo("SAR");
        assertThatThrownBy(() -> Currencies.resolveSarFirst("USD"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SAR-first");
        assertThat(Currencies.isSarFirstSupported("SAR")).isTrue();
        assertThat(Currencies.isSarFirstSupported("USD")).isFalse();
    }

    @Test
    void requireSar() {
        assertThat(Currencies.requireSar(null)).isEqualTo("SAR");
        assertThat(Currencies.requireSar("sar")).isEqualTo("SAR");
        assertThatThrownBy(() -> Currencies.requireSar("USD"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be SAR");
    }

    @Test
    void requireAllowed() {
        assertThat(Currencies.requireAllowed("SAR", Set.of("SAR", "USD"))).isEqualTo("SAR");
        assertThatThrownBy(() -> Currencies.requireAllowed("EUR", Set.of("SAR", "USD")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not allowed");
    }

    @Test
    void requireSame_and_requireMatchesDefault() {
        Currencies.requireSame("sar", "SAR");
        assertThatThrownBy(() -> Currencies.requireSame("SAR", "USD"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mismatch");

        Currencies.requireMatchesDefault(null);
        Currencies.requireMatchesDefault("SAR");
        assertThatThrownBy(() -> Currencies.requireMatchesDefault("USD"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SAR-first");
    }

    @Test
    void isValidIso_and_isResolvable() {
        assertThat(Currencies.isValidIso(null)).isFalse();
        assertThat(Currencies.isValidIso("SAR")).isTrue();
        assertThat(Currencies.isResolvable(null)).isTrue();
        assertThat(Currencies.isResolvable("USD")).isTrue();
        assertThat(Currencies.isResolvable("NOPE")).isFalse();
        assertThat(Currencies.isDefault("sar")).isTrue();
        assertThat(CurrencyCodes.isWellFormed("SAR")).isTrue();
        assertThat(CurrencyCodes.isIso4217("SAR")).isTrue();
        assertThat(CurrencyCodes.isIso4217("ABC")).isFalse();
    }

    @Test
    void normalize_rejectsBlank() {
        assertThatThrownBy(() -> Currencies.normalize(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("required");
    }
}
