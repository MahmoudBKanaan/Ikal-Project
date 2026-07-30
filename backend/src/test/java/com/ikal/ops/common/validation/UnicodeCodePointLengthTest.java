package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for reusable Unicode code-point length utilities (SKB §8.7).
 *
 * <p><strong>Add reusable Unicode code-point length validator.</strong>
 */
@Tag("unit")
class UnicodeCodePointLengthTest {

    @Test
    void countsCodePointsNotUtf16Units() {
        String emoji = "A😀B";
        assertThat(emoji.length()).isEqualTo(4);
        assertThat(UnicodeCodePointLength.of(emoji)).isEqualTo(3);

        String arabic = "إكال";
        assertThat(UnicodeCodePointLength.of(arabic)).isEqualTo(4);
        assertThat(UnicodeCodePointLength.of(null)).isZero();
        assertThat(UnicodeCodePointLength.of("")).isZero();
    }

    @Test
    void isBetweenInclusive() {
        assertThat(UnicodeCodePointLength.isBetween("كبسة", 1, 10)).isTrue();
        assertThat(UnicodeCodePointLength.isBetween("كبسة", 4, 4)).isTrue();
        assertThat(UnicodeCodePointLength.isBetween("كبسة", 5, 10)).isFalse();
        assertThat(UnicodeCodePointLength.isBetween(null, 0, 0)).isTrue();
        assertThat(UnicodeCodePointLength.isBetween(null, 1, 5)).isFalse();
    }

    @Test
    void isAtMostAndIsAtLeast() {
        assertThat(UnicodeCodePointLength.isAtMost("abc", 3)).isTrue();
        assertThat(UnicodeCodePointLength.isAtMost("abcd", 3)).isFalse();
        assertThat(UnicodeCodePointLength.isAtLeast("ab", 2)).isTrue();
        assertThat(UnicodeCodePointLength.isAtLeast("a", 2)).isFalse();
        assertThat(UnicodeCodePointLength.isAtMost(null, 0)).isTrue();
    }

    @Test
    void rejectsInvalidBounds() {
        assertThatThrownBy(() -> UnicodeCodePointLength.isBetween("x", -1, 5))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UnicodeCodePointLength.isBetween("x", 5, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UnicodeCodePointLength.isAtMost("x", -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void arabicSafeUtilsDelegatesToUnicodeCodePointLength() {
        String value = "تشيزي😀";
        assertThat(ArabicSafeStringUtils.codePointLength(value))
                .isEqualTo(UnicodeCodePointLength.of(value));
        assertThat(ArabicSafeStringUtils.isWithinMaxCodePoints(value, 10))
                .isEqualTo(UnicodeCodePointLength.isAtMost(value, 10));
    }
}
