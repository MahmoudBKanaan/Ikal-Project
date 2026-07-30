package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for reusable Arabic-safe string validation utilities (SKB §8.7).
 *
 * <p><strong>Add reusable Arabic-safe string validation utilities.</strong>
 */
@Tag("unit")
class ArabicSafeStringUtilsTest {

    @Test
    void countsLengthByUnicodeCodePointsNotUtf16CharsAlone() {
        // Emoji is one code point, two UTF-16 chars
        String emoji = "A😀B";
        assertThat(emoji.length()).isEqualTo(4);
        assertThat(ArabicSafeStringUtils.codePointLength(emoji)).isEqualTo(3);

        String arabic = "إكال";
        assertThat(ArabicSafeStringUtils.codePointLength(arabic)).isEqualTo(4);
        assertThat(ArabicSafeStringUtils.codePointLength(null)).isZero();
        assertThat(ArabicSafeStringUtils.codePointLength("")).isZero();
    }

    @Test
    void isWithinMaxCodePoints() {
        assertThat(ArabicSafeStringUtils.isWithinMaxCodePoints("تشيزي", 5)).isTrue();
        assertThat(ArabicSafeStringUtils.isWithinMaxCodePoints("تشيزي", 3)).isFalse();
        assertThat(ArabicSafeStringUtils.isWithinMaxCodePoints(null, 0)).isTrue();
        assertThatThrownBy(() -> ArabicSafeStringUtils.isWithinMaxCodePoints("x", -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doesNotRejectArabicCharacters() {
        assertThat(ArabicSafeStringUtils.containsArabicScript("شركة إكال للأغذية")).isTrue();
        assertThat(ArabicSafeStringUtils.isAllowedBilingualText("شركة إكال")).isTrue();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText("لقمة - Luqma")).isTrue();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText("كباب ١٢٣")).isTrue();
        // Diacritic-friendly Arabic
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText("مَرْحَباً")).isTrue();
    }

    @Test
    void allowsEnglishAndMixedBilingualText() {
        assertThat(ArabicSafeStringUtils.isAllowedBilingualText("CheesyPal")).isTrue();
        assertThat(ArabicSafeStringUtils.isAllowedBilingualText("SHabab / شباب")).isTrue();
        assertThat(ArabicSafeStringUtils.isAllowedBilingualText("Price: 12.50 SAR")).isTrue();
        assertThat(ArabicSafeStringUtils.describeScriptMix("شباب SHabab")).isEqualTo("arabic+latin");
    }

    @Test
    void rejectsControlCharacters() {
        assertThat(ArabicSafeStringUtils.isSafePlainText("a\nb")).isFalse();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText("اسم\u0000")).isFalse();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText("x\ty", 100))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.CONTROL_CHARACTERS);
    }

    @Test
    void rejectsDangerousMarkupOnPlainTextFields() {
        assertThat(ArabicSafeStringUtils.containsDangerousMarkup("<script>alert(1)</script>")).isTrue();
        assertThat(ArabicSafeStringUtils.containsDangerousMarkup("javascript:alert(1)")).isTrue();
        assertThat(ArabicSafeStringUtils.containsDangerousMarkup("<img src=x onerror=alert(1)>")).isTrue();
        assertThat(ArabicSafeStringUtils.isSafePlainText("Hello <b>world</b>")).isTrue(); // simple tags not all blocked
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText("<script>x</script>")).isFalse();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText("<script>", 100))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.DANGEROUS_MARKUP);
    }

    @Test
    void normalizeWhitespacePreservesArabicSpelling() {
        assertThat(ArabicSafeStringUtils.normalizeWhitespace("  شركة   إكال  "))
                .isEqualTo("شركة إكال");
        assertThat(ArabicSafeStringUtils.normalizeWhitespace("مَرْحَباً   بكم"))
                .isEqualTo("مَرْحَباً بكم");
        assertThat(ArabicSafeStringUtils.normalizeWhitespace(null)).isNull();
        assertThat(ArabicSafeStringUtils.normalizeWhitespace("")).isEmpty();
    }

    @Test
    void arabicIndicDigitsAreRecognizedAndAllowed() {
        assertThat(ArabicSafeStringUtils.isArabicIndicDigit('٥')).isTrue();
        assertThat(ArabicSafeStringUtils.isArabicIndicDigit('5')).isFalse();
        assertThat(ArabicSafeStringUtils.isWesternDigit('5')).isTrue();
        assertThat(ArabicSafeStringUtils.isAllowedBilingualText("طلب رقم ٥٥")).isTrue();
    }

    @Test
    void maxCodePointValidationReportsTooLong() {
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText("abcdef", 3))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.TOO_LONG);
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText("abcdef", 3)).isFalse();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText("abc", 3)).isTrue();
    }

    @Test
    void lowerCaseLatinOnlyLeavesArabicUnchanged() {
        assertThat(ArabicSafeStringUtils.lowerCaseLatinOnly("IKAL إكال"))
                .isEqualTo("ikal إكال");
    }

    @Test
    void nullIsValidForPlainTextHelpers() {
        assertThat(ArabicSafeStringUtils.isSafePlainText(null)).isTrue();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText(null)).isTrue();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText(null, 10))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.NONE);
    }
}
