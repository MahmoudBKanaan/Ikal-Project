package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for control-character rejection rules (SKB §8.7).
 *
 * <p><strong>Add validation against control characters in request text fields where
 * appropriate.</strong>
 */
@Tag("unit")
class TextControlCharacterRulesTest {

    @Test
    void allowsArabicEnglishSpacesAndPunctuation() {
        assertThat(TextControlCharacterRules.hasNoControlCharacters("Ikal Foods")).isTrue();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("شركة إكال")).isTrue();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("Name-١23 / AR")).isTrue();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("café")).isTrue();
    }

    @Test
    void rejectsAsciiControlCharactersByDefault() {
        assertThat(TextControlCharacterRules.hasNoControlCharacters("a\nb")).isFalse();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("a\rb")).isFalse();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("a\tb")).isFalse();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("a\u0000b")).isFalse();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("a\u001Fb")).isFalse();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("a\u007Fb")).isFalse();
    }

    @Test
    void allowNewlinesPermitsCrLfButStillRejectsOtherControls() {
        assertThat(TextControlCharacterRules.hasNoDisallowedControlCharacters("line1\nline2", true, false))
                .isTrue();
        assertThat(TextControlCharacterRules.hasNoDisallowedControlCharacters("line1\r\nline2", true, false))
                .isTrue();
        assertThat(TextControlCharacterRules.hasNoDisallowedControlCharacters("a\u0000b", true, false))
                .isFalse();
        assertThat(TextControlCharacterRules.hasNoDisallowedControlCharacters("a\tb", true, false))
                .isFalse();
    }

    @Test
    void allowTabsPermitsTab() {
        assertThat(TextControlCharacterRules.hasNoDisallowedControlCharacters("a\tb", false, true))
                .isTrue();
    }

    @Test
    void nullAndEmptyHaveNoControlCharacters() {
        assertThat(TextControlCharacterRules.hasNoControlCharacters(null)).isTrue();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("")).isTrue();
        assertThat(TextControlCharacterRules.containsDisallowedControlCharacter(null, false, false))
                .isFalse();
    }

    @Test
    void spaceIsNotAControlCharacter() {
        assertThat(TextControlCharacterRules.hasNoControlCharacters("a b")).isTrue();
        assertThat(TextControlCharacterRules.hasNoControlCharacters(" ")).isTrue();
    }
}
