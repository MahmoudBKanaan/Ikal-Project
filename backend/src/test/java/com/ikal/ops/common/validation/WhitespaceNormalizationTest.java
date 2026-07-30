package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for reusable whitespace normalization utility (SKB §8.7).
 *
 * <p><strong>Add reusable whitespace normalization utility.</strong>
 */
@Tag("unit")
class WhitespaceNormalizationTest {

    @Test
    void collapse_collapsesRunsAndTrimsEnds() {
        assertThat(WhitespaceNormalization.collapse("  شركة   إكال  ")).isEqualTo("شركة إكال");
        assertThat(WhitespaceNormalization.collapse("a\t\tb")).isEqualTo("a b");
        assertThat(WhitespaceNormalization.collapse("x\n\ny")).isEqualTo("x y");
        assertThat(WhitespaceNormalization.collapse(null)).isNull();
        assertThat(WhitespaceNormalization.collapse("")).isEmpty();
        assertThat(WhitespaceNormalization.collapse("   ")).isEmpty();
    }

    @Test
    void collapse_preservesArabicSpellingAndDiacritics() {
        assertThat(WhitespaceNormalization.collapse("مَرْحَباً   بكم")).isEqualTo("مَرْحَباً بكم");
        // Tatweel and letters must not be stripped by whitespace normalization.
        assertThat(WhitespaceNormalization.collapse("شــركة")).isEqualTo("شــركة");
        assertThat(WhitespaceNormalization.collapse("كبسة 123")).isEqualTo("كبسة 123");
        assertThat(WhitespaceNormalization.collapse("٠٥٥  ١٢٣")).isEqualTo("٠٥٥ ١٢٣");
    }

    @Test
    void collapse_treatsNbspAndSpaceLikeSeparatorsAsWhitespace() {
        String withNbsp = "a" + '\u00A0' + '\u00A0' + "b";
        assertThat(WhitespaceNormalization.collapse(withNbsp)).isEqualTo("a b");

        String withNarrow = "a" + '\u202F' + "b";
        assertThat(WhitespaceNormalization.collapse(withNarrow)).isEqualTo("a b");

        String withFigure = "a" + '\u2007' + "b";
        assertThat(WhitespaceNormalization.collapse(withFigure)).isEqualTo("a b");
    }

    @Test
    void trim_removesEndsOnly() {
        assertThat(WhitespaceNormalization.trim("  a  b  ")).isEqualTo("a  b");
        assertThat(WhitespaceNormalization.trim("\u00A0hello\u00A0")).isEqualTo("hello");
        assertThat(WhitespaceNormalization.trim(null)).isNull();
        assertThat(WhitespaceNormalization.trim("")).isEmpty();
        assertThat(WhitespaceNormalization.trim("no-trim")).isEqualTo("no-trim");
    }

    @Test
    void collapseHorizontal_preservesNewlinesAndCollapsesPerLine() {
        assertThat(WhitespaceNormalization.collapseHorizontal("  hello  \n  world  "))
                .isEqualTo("hello\nworld");
        assertThat(WhitespaceNormalization.collapseHorizontal("a\r\nb")).isEqualTo("a\nb");
        assertThat(WhitespaceNormalization.collapseHorizontal("line1\n\nline2")).isEqualTo("line1\n\nline2");
        assertThat(WhitespaceNormalization.collapseHorizontal("  شركة  \n  إكال  "))
                .isEqualTo("شركة\nإكال");
        assertThat(WhitespaceNormalization.collapseHorizontal(null)).isNull();
        assertThat(WhitespaceNormalization.collapseHorizontal("")).isEmpty();
    }

    @Test
    void isBlank_and_isNotBlank() {
        assertThat(WhitespaceNormalization.isBlank(null)).isTrue();
        assertThat(WhitespaceNormalization.isBlank("")).isTrue();
        assertThat(WhitespaceNormalization.isBlank(" \t\n\u00A0")).isTrue();
        assertThat(WhitespaceNormalization.isBlank("a")).isFalse();
        assertThat(WhitespaceNormalization.isBlank(" ك ")).isFalse();

        assertThat(WhitespaceNormalization.isNotBlank("x")).isTrue();
        assertThat(WhitespaceNormalization.isNotBlank(" ")).isFalse();
    }

    @Test
    void isWhitespaceCodePoint_matchesAsciiAndNbsp() {
        assertThat(WhitespaceNormalization.isWhitespaceCodePoint(' ')).isTrue();
        assertThat(WhitespaceNormalization.isWhitespaceCodePoint('\t')).isTrue();
        assertThat(WhitespaceNormalization.isWhitespaceCodePoint('\n')).isTrue();
        assertThat(WhitespaceNormalization.isWhitespaceCodePoint(WhitespaceNormalization.NO_BREAK_SPACE))
                .isTrue();
        assertThat(WhitespaceNormalization.isWhitespaceCodePoint('ك')).isFalse();
        assertThat(WhitespaceNormalization.isWhitespaceCodePoint('A')).isFalse();
    }

    @Test
    void arabicSafeUtilsDelegatesToWhitespaceNormalization() {
        String sample = "  SHabab   شباب  ";
        assertThat(ArabicSafeStringUtils.normalizeWhitespace(sample))
                .isEqualTo(WhitespaceNormalization.collapse(sample))
                .isEqualTo("SHabab شباب");
    }
}
