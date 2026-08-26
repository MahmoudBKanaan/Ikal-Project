package com.ikal.ops.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class LocationLocalesTest {
    @Test
    void treatsArabicLanguageTagsAsArabicAndEnglishAsEnglish() {
        assertThat(LocationLocales.isArabic("ar")).isTrue();
        assertThat(LocationLocales.isArabic("ar-SA")).isTrue();
        assertThat(LocationLocales.isArabic("AR-sa")).isTrue();
        assertThat(LocationLocales.isArabic("en")).isFalse();
        assertThat(LocationLocales.isArabic("en-US")).isFalse();
        assertThat(LocationLocales.isArabic(null)).isFalse();
    }
}
