package com.ikal.ops.common.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver.BilingualText;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for reusable localized display-field resolver (SKB §8.4, §8.5).
 *
 * <p><strong>Add reusable localized display-field resolver.</strong>
 */
@Tag("unit")
class LocalizedDisplayFieldResolverTest {

    @Test
    void prefersArabicForArabicLocales() {
        assertThat(LocalizedDisplayFieldResolver.resolve("كبسة", "Kabsa", "ar")).isEqualTo("كبسة");
        assertThat(LocalizedDisplayFieldResolver.resolve("كبسة", "Kabsa", "ar-SA")).isEqualTo("كبسة");
        assertThat(LocalizedDisplayFieldResolver.resolve("كبسة", "Kabsa", "AR-sa")).isEqualTo("كبسة");
        assertThat(LocalizedDisplayFieldResolver.prefersArabic("ar")).isTrue();
        assertThat(LocalizedDisplayFieldResolver.primaryLanguage("ar-SA")).isEqualTo("ar");
    }

    @Test
    void prefersEnglishForEnglishAndOtherLocales() {
        assertThat(LocalizedDisplayFieldResolver.resolve("كبسة", "Kabsa", "en")).isEqualTo("Kabsa");
        assertThat(LocalizedDisplayFieldResolver.resolve("كبسة", "Kabsa", "en-US")).isEqualTo("Kabsa");
        assertThat(LocalizedDisplayFieldResolver.resolve("كبسة", "Kabsa", "fr")).isEqualTo("Kabsa");
        assertThat(LocalizedDisplayFieldResolver.resolve("كبسة", "Kabsa", (String) null)).isEqualTo("Kabsa");
        assertThat(LocalizedDisplayFieldResolver.prefersEnglish("en")).isTrue();
        assertThat(LocalizedDisplayFieldResolver.primaryLanguage("en")).isEqualTo("en");
    }

    @Test
    void fallsBackToOtherLanguageWhenPreferredBlank() {
        assertThat(LocalizedDisplayFieldResolver.resolve(null, "Kabsa", "ar")).isEqualTo("Kabsa");
        assertThat(LocalizedDisplayFieldResolver.resolve("  ", "Kabsa", "ar")).isEqualTo("Kabsa");
        assertThat(LocalizedDisplayFieldResolver.resolve("كبسة", null, "en")).isEqualTo("كبسة");
        assertThat(LocalizedDisplayFieldResolver.resolve("كبسة", "  ", "en")).isEqualTo("كبسة");
    }

    @Test
    void returnsDefaultOrNullWhenBothBlank() {
        assertThat(LocalizedDisplayFieldResolver.resolve(null, null, "ar")).isNull();
        assertThat(LocalizedDisplayFieldResolver.resolve("  ", "", "en")).isNull();
        assertThat(LocalizedDisplayFieldResolver.resolve(null, null, "ar", "N/A")).isEqualTo("N/A");
        assertThat(LocalizedDisplayFieldResolver.resolveOptional(null, null, "en")).isEmpty();
        assertThat(LocalizedDisplayFieldResolver.resolveOptional("كبسة", null, "en")).contains("كبسة");
    }

    @Test
    void semanticAliases_displayNameTitleDescription() {
        assertThat(LocalizedDisplayFieldResolver.displayName("شباب", "SHabab", "ar")).isEqualTo("شباب");
        assertThat(LocalizedDisplayFieldResolver.displayTitle("عن إكال", "About Ikal", "en"))
                .isEqualTo("About Ikal");
        assertThat(LocalizedDisplayFieldResolver.displayDescription("وصف", "Description", "ar"))
                .isEqualTo("وصف");
    }

    @Test
    void resolvesFromRequestContextLocale() {
        RequestContext arContext = RequestContext.anonymous(UUID.randomUUID(), "ar");
        RequestContext enContext = RequestContext.anonymous(UUID.randomUUID(), "en");

        assertThat(LocalizedDisplayFieldResolver.resolve("لقمة", "Luqma", arContext)).isEqualTo("لقمة");
        assertThat(LocalizedDisplayFieldResolver.resolve("لقمة", "Luqma", enContext)).isEqualTo("Luqma");
        assertThat(LocalizedDisplayFieldResolver.resolve("لقمة", "Luqma", (RequestContext) null))
                .isEqualTo("Luqma");
    }

    @Test
    void resolvesFromJavaLocale() {
        assertThat(LocalizedDisplayFieldResolver.resolve("ع", "E", Locale.forLanguageTag("ar-SA")))
                .isEqualTo("ع");
        assertThat(LocalizedDisplayFieldResolver.resolve("ع", "E", Locale.ENGLISH)).isEqualTo("E");
        assertThat(LocalizedDisplayFieldResolver.resolve("ع", "E", (Locale) null)).isEqualTo("E");
    }

    @Test
    void bilingualTextValueObject() {
        BilingualText text = BilingualText.of("  شهيلا  ", "  SH'Hala  ");
        assertThat(text.textAr()).isEqualTo("شهيلا");
        assertThat(text.textEn()).isEqualTo("SH'Hala");
        assertThat(text.resolve("ar")).isEqualTo("شهيلا");
        assertThat(text.resolve(Locale.ENGLISH)).isEqualTo("SH'Hala");
        assertThat(BilingualText.of(null, null).isBlank()).isTrue();
        assertThat(LocalizedDisplayFieldResolver.resolve(text, "ar")).isEqualTo("شهيلا");
        assertThat(LocalizedDisplayFieldResolver.resolve((BilingualText) null, "en")).isNull();
    }

    @Test
    void trimsEndsButDoesNotCollapseInternalSpacing() {
        assertThat(LocalizedDisplayFieldResolver.resolve("  a  b  ", "x", "ar")).isEqualTo("a  b");
        assertThat(ApiMeta.isArabicLocale("ar")).isTrue();
    }
}
