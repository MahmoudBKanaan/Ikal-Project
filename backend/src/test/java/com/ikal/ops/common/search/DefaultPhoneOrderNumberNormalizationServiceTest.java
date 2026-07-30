package com.ikal.ops.common.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for reusable phone/order number normalization (SKB §8.6).
 *
 * <p><strong>Add reusable phone/order number normalization service.</strong>
 */
@Tag("unit")
class DefaultPhoneOrderNumberNormalizationServiceTest {

    private PhoneOrderNumberNormalizationService service;

    @BeforeEach
    void setUp() {
        service = new DefaultPhoneOrderNumberNormalizationService();
    }

    @Test
    void nullInputsReturnNull() {
        assertThat(service.normalizePhone(null)).isNull();
        assertThat(service.normalizeOrderNumber(null)).isNull();
        assertThat(service.normalizeDigitsOnly(null)).isNull();
    }

    @Test
    void normalizePhoneStripsSeparatorsAndPlus() {
        assertThat(service.normalizePhone("+966 55 123 4567")).isEqualTo("966551234567");
        assertThat(service.normalizePhone("055-123-4567")).isEqualTo("966551234567");
        assertThat(service.normalizePhone("(055) 123 4567")).isEqualTo("966551234567");
    }

    @Test
    void normalizePhoneCanonicalizesSaudiMobileForms() {
        assertThat(service.normalizePhone("0551234567")).isEqualTo("966551234567");
        assertThat(service.normalizePhone("551234567")).isEqualTo("966551234567");
        assertThat(service.normalizePhone("966551234567")).isEqualTo("966551234567");
        assertThat(service.normalizePhone("+966551234567")).isEqualTo("966551234567");
        assertThat(service.normalizePhone("00966551234567")).isEqualTo("966551234567");
    }

    @Test
    void normalizePhoneMapsArabicIndicDigits() {
        assertThat(service.normalizePhone("٠٥٥١٢٣٤٥٦٧")).isEqualTo("966551234567");
        assertThat(service.normalizePhone("٠٥٥-١٢٣-٤٥٦٧")).isEqualTo("966551234567");
    }

    @Test
    void phonesMatchAcrossFormatsAndScripts() {
        assertThat(service.phonesMatch("0551234567", "+966551234567")).isTrue();
        assertThat(service.phonesMatch("٠٥٥١٢٣٤٥٦٧", "0551234567")).isTrue();
        assertThat(service.phonesMatch("0551234567", "0559999999")).isFalse();
        assertThat(service.phonesMatch(null, null)).isTrue();
        assertThat(service.phonesMatch("0551234567", null)).isFalse();
    }

    @Test
    void normalizeOrderNumberKeepsAlphanumericUppercase() {
        assertThat(service.normalizeOrderNumber("ord-2026-00ab")).isEqualTo("ORD202600AB");
        assertThat(service.normalizeOrderNumber("  IK-١٢٣  ")).isEqualTo("IK123");
        assertThat(service.normalizeOrderNumber("order #42!")).isEqualTo("ORDER42");
    }

    @Test
    void orderNumbersMatchIgnoringSeparatorsAndCase() {
        assertThat(service.orderNumbersMatch("ord-100", "ORD100")).isTrue();
        assertThat(service.orderNumbersMatch("A-١", "A1")).isTrue();
        assertThat(service.orderNumbersMatch("ORD1", "ORD2")).isFalse();
    }

    @Test
    void normalizeDigitsOnlyExtractsWesternDigits() {
        assertThat(service.normalizeDigitsOnly("+966-55-abc-12")).isEqualTo("9665512");
        assertThat(service.normalizeDigitsOnly("طلب ٥٥")).isEqualTo("55");
        assertThat(service.normalizeDigitsOnly("")).isEmpty();
    }

    @Test
    void blankPhoneAfterStripIsEmpty() {
        assertThat(service.normalizePhone("   ---   ")).isEmpty();
        assertThat(service.normalizePhone("()")).isEmpty();
    }
}
