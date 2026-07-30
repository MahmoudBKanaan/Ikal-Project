package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CustomerPhoneMaskerTest {

    @Test
    void masksAllButFinalFourDigits() {
        assertThat(CustomerPhoneMasker.mask("+966 50 123 4567"))
                .isEqualTo("********4567");
    }

    @Test
    void handlesArabicIndicDigitsWithoutExposingPrefix() {
        assertThat(CustomerPhoneMasker.mask("+٩٦٦٥٠١٢٣٤٥٦٧"))
                .isEqualTo("********٤٥٦٧");
    }

    @Test
    void fullyMasksShortValuesAndPreservesNullSemantics() {
        assertThat(CustomerPhoneMasker.mask("1234")).isEqualTo("****");
        assertThat(CustomerPhoneMasker.mask(null)).isNull();
        assertThat(CustomerPhoneMasker.mask("  ")).isNull();
    }
}
