package com.ikal.ops.common.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for reusable Arabic search normalization (SKB §8.6).
 *
 * <p><strong>Add reusable Arabic search normalization service.</strong>
 */
@Tag("unit")
class DefaultArabicSearchNormalizationServiceTest {

    private ArabicSearchNormalizationService service;

    @BeforeEach
    void setUp() {
        service = new DefaultArabicSearchNormalizationService();
    }

    @Test
    void returnsNullForNullInput() {
        assertThat(service.normalizeForSearch(null)).isNull();
        assertThat(service.normalizeForPhoneOrOrderSearch(null)).isNull();
    }

    @Test
    void doesNotMutateDisplaySemanticsOfEmpty() {
        assertThat(service.normalizeForSearch("")).isEmpty();
    }

    @Test
    void normalizesAlefVariantsToBareAlef() {
        // أ إ آ → ا
        assertThat(service.normalizeForSearch("أحمد")).isEqualTo("احمد");
        assertThat(service.normalizeForSearch("إبراهيم")).isEqualTo("ابراهيم");
        assertThat(service.normalizeForSearch("آخر")).isEqualTo("اخر");
        assertThat(service.normalizeForSearch("أحمد"))
                .isEqualTo(service.normalizeForSearch("احمد"));
    }

    @Test
    void normalizesExtendedAlefVariantsToBareAlef() {
        assertThat(service.normalizeForSearch("ٱ ٲ ٳ ٵ"))
                .isEqualTo("ا ا ا ا");
    }

    @Test
    void normalizesAlefMaqsuraToYeh() {
        assertThat(service.normalizeForSearch("على")).isEqualTo("علي");
        assertThat(service.normalizeForSearch("مستشفى"))
                .isEqualTo(service.normalizeForSearch("مستشفي"));
    }

    @Test
    void normalizesTehMarbutaToHehForSearch() {
        assertThat(service.normalizeForSearch("شركة")).isEqualTo("شركه");
        assertThat(service.normalizeForSearch("لقمة"))
                .isEqualTo(service.normalizeForSearch("لقمه"));
    }

    @Test
    void removesTatweel() {
        assertThat(service.normalizeForSearch("شــركة")).isEqualTo("شركه");
    }

    @Test
    void removesTatweelAtEveryPositionWithoutRemovingArabicLetters() {
        assertThat(service.normalizeForSearch("ــالـمـطـعـمــ"))
                .isEqualTo("المطعم");
        assertThat(service.normalizeForSearch("ـــ")).isEmpty();
        assertThat(service.normalizeForSearch("الـمـطـعـم"))
                .isEqualTo(service.normalizeForSearch("المطعم"));
    }

    @Test
    void removesOptionalDiacritics() {
        assertThat(service.normalizeForSearch("مَرْحَباً")).isEqualTo("مرحبا");
        assertThat(service.normalizeForSearch("كَبْسَة"))
                .isEqualTo(service.normalizeForSearch("كبسة"));
    }

    @Test
    void fullyVocalizedAndUnvocalizedArabicProduceTheSameSearchKey() {
        String vocalized = "مُحَمَّدٌ";
        String unvocalized = "محمد";

        assertThat(service.normalizeForSearch(vocalized))
                .isEqualTo(service.normalizeForSearch(unvocalized))
                .isEqualTo("محمد");
        assertThat(vocalized).isEqualTo("مُحَمَّدٌ");
    }

    @Test
    void diacriticOnlyInputProducesAnEmptySearchKey() {
        assertThat(service.normalizeForSearch("ًٌٍَُِّْ")).isEmpty();
    }

    @Test
    void removesQuranicAndExtendedArabicCombiningMarks() {
        assertThat(service.normalizeForSearch("ٱلۡحَمۡدُ"))
                .isEqualTo("الحمد");
        assertThat(service.normalizeForSearch("اࣰحمد"))
                .isEqualTo("احمد");
    }

    @Test
    void lowercasesLatinOnlyAndPreservesArabicLettersExceptSearchRules() {
        assertThat(service.normalizeForSearch("SHabab شباب")).isEqualTo("shabab شباب");
        assertThat(service.normalizeForSearch("IKAL إكال")).isEqualTo("ikal اكال");
    }

    @Test
    void collapsesWhitespace() {
        assertThat(service.normalizeForSearch("  شركة   إكال  ")).isEqualTo("شركه اكال");
    }

    @Test
    void phoneOrOrderSearchMapsArabicIndicDigitsToWestern() {
        assertThat(service.normalizeForPhoneOrOrderSearch("٠٥٥١٢٣٤٥٦٧")).isEqualTo("0551234567");
        assertThat(service.normalizeForPhoneOrOrderSearch("طلب رقم ٥٥"))
                .isEqualTo("طلب رقم 55");
        // General search does not map digits (display-oriented token still keeps Eastern digits)
        assertThat(service.normalizeForSearch("٥٥")).isEqualTo("٥٥");
    }

    @Test
    void phoneOrOrderSearchMapsExtendedArabicIndicDigitsToWestern() {
        assertThat(service.normalizeForPhoneOrOrderSearch("۰۵۵۱۲۳۴۵۶۷"))
                .isEqualTo("0551234567");
    }

    @Test
    void phoneOrOrderSearchNormalizesMixedArabicPersianAndWesternNumerals() {
        assertThat(service.normalizeForPhoneOrOrderSearch("طلب ١2۳-٤5۶"))
                .isEqualTo("طلب 123-456");
        assertThat(service.normalizeForPhoneOrOrderSearch("ORDER-123456"))
                .isEqualTo("order-123456");
        assertThat(service.normalizeForPhoneOrOrderSearch("طلب ١٢٣"))
                .isEqualTo(service.normalizeForPhoneOrOrderSearch("طلب 123"));
    }

    @Test
    void generalSearchLeavesNumeralScriptUntouched() {
        assertThat(service.normalizeForSearch("الطلب ١۲3"))
                .isEqualTo("الطلب ١۲3");
    }

    @Test
    void matchesNormalizedFindsAlefVariantEquivalence() {
        assertThat(service.matchesNormalized("احمد", "أحمد محمد")).isTrue();
        assertThat(service.matchesNormalized("أحمد", "احمد")).isTrue();
        assertThat(service.matchesNormalized("كبسة", "دجاج")).isFalse();
        assertThat(service.matchesNormalized(null, null)).isTrue();
        assertThat(service.matchesNormalized("x", null)).isFalse();
    }

    @Test
    void originalDisplayTextIsNotRequiredToEqualNormalizedForm() {
        String original = "أَحْمَدْ";
        String normalized = service.normalizeForSearch(original);
        assertThat(normalized).isEqualTo("احمد");
        assertThat(original).isNotEqualTo(normalized);
    }

    @Test
    void brandStyleNamesNormalizeConsistently() {
        assertThat(service.normalizeForSearch("SH’Hala")).isEqualToIgnoringCase(
                service.normalizeForSearch("sh’hala").toLowerCase());
        assertThat(service.normalizeForSearch("تشيزي بال"))
                .isEqualTo(service.normalizeForSearch("تشيزي   بال"));
    }
}
