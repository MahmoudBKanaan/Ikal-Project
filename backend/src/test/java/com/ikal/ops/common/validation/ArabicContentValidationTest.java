package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Validation tests for Arabic and bilingual plain-text content (SKB §8.7).
 *
 * <p><strong>Add validation tests for Arabic names, Arabic descriptions, Arabic punctuation,
 * Arabic numerals, and mixed Arabic/English text.</strong>
 *
 * <p>Covers utilities ({@link ArabicSafeStringUtils}) and Bean Validation ({@link ArabicSafeText})
 * for display-style fields that must <strong>not</strong> reject Arabic.
 */
@Tag("unit")
class ArabicContentValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        if (factory != null) {
            factory.close();
        }
    }

    /** Minimal bilingual name/description request shape used by product, brand, menu fields. */
    static class BilingualContentRequest {
        @ArabicSafeText(maxCodePoints = 120)
        String nameAr;

        @ArabicSafeText(maxCodePoints = 120)
        String nameEn;

        @ArabicSafeText(maxCodePoints = 500)
        String descriptionAr;

        @ArabicSafeText(maxCodePoints = 500)
        String descriptionEn;

        BilingualContentRequest(String nameAr, String nameEn, String descriptionAr, String descriptionEn) {
            this.nameAr = nameAr;
            this.nameEn = nameEn;
            this.descriptionAr = descriptionAr;
            this.descriptionEn = descriptionEn;
        }
    }

    static class NameOnlyRequest {
        @ArabicSafeText(maxCodePoints = 80)
        String name;

        NameOnlyRequest(String name) {
            this.name = name;
        }
    }

    // -------------------------------------------------------------------------
    // Arabic names
    // -------------------------------------------------------------------------

    @Test
    void acceptsArabicNames_personBrandAndProduct() {
        // Add validation tests for Arabic names.
        assertValidPlain("محمد العسيري");
        assertValidPlain("شركة إكال للأغذية");
        assertValidPlain("شَّهالة");
        assertValidPlain("شباب");
        assertValidPlain("تشيزي بال");
        assertValidPlain("لقمة");
        assertValidPlain("كباب ملكي");
        assertValidPlain("مَرْحَباً"); // diacritics must not be rejected

        assertThat(validator.validate(new NameOnlyRequest("محمد العسيري"))).isEmpty();
        assertThat(validator.validate(new NameOnlyRequest("شركة إكال للأغذية"))).isEmpty();
        assertThat(validator.validate(new NameOnlyRequest("لقمة"))).isEmpty();

        assertThat(ArabicSafeStringUtils.containsArabicScript("محمد العسيري")).isTrue();
        assertThat(ArabicSafeStringUtils.describeScriptMix("محمد")).isEqualTo("arabic");
    }

    @Test
    void acceptsArabicNames_withTatweelAndCommonConnectors() {
        assertValidPlain("الشــركة"); // tatweel
        assertValidPlain("أبو-أحمد");
        assertValidPlain("عبد_الله");
        assertThat(validator.validate(new NameOnlyRequest("أبو-أحمد"))).isEmpty();
    }

    // -------------------------------------------------------------------------
    // Arabic descriptions
    // -------------------------------------------------------------------------

    @Test
    void acceptsArabicDescriptions_menuAndProductCopy() {
        // Add validation tests for Arabic descriptions.
        String menuDescription =
                "وصف الطبق: كبسة لحم طازجة مع أرز بسمتي وتوابل خاصة، تُقدم ساخنة مع السلطة.";
        String productDescription =
                "مشروب الشاي الأسود المحضّر يومياً، مناسب مع السمبوسة والجبن.";
        String brandBlurb = "تجربة طلب مميزة عبر التطبيق مع توصيل سريع وخدمة عملاء.";

        assertValidPlain(menuDescription);
        assertValidPlain(productDescription);
        assertValidPlain(brandBlurb);

        Set<ConstraintViolation<BilingualContentRequest>> violations = validator.validate(
                new BilingualContentRequest(
                        "كبسة لحم",
                        "Meat Kabsa",
                        menuDescription,
                        "Fresh meat kabsa with basmati rice."));

        assertThat(violations).isEmpty();
        assertThat(ArabicSafeStringUtils.codePointLength(menuDescription)).isPositive();
        assertThat(ArabicSafeStringUtils.isWithinMaxCodePoints(menuDescription, 500)).isTrue();
    }

    @Test
    void acceptsArabicDescriptions_withNewlinesOnlyWhenControlsAllowedElsewhere() {
        // Plain-text @ArabicSafeText / isValidArabicSafePlainText rejects CR/LF by default.
        String multiline = "سطر أول\nسطر ثاني";
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText(multiline)).isFalse();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText(multiline, 200))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.CONTROL_CHARACTERS);

        // Same content without controls remains valid description text.
        assertValidPlain("سطر أول سطر ثاني");
    }

    // -------------------------------------------------------------------------
    // Arabic punctuation
    // -------------------------------------------------------------------------

    @Test
    void acceptsArabicAndCommonPunctuationInNamesAndDescriptions() {
        // Add validation tests for Arabic punctuation.
        // Arabic question mark ؟ (U+061F), Arabic semicolon ؛ (U+061B), Arabic comma ، (U+060C)
        assertValidPlain("هل هذا متاح؟");
        assertValidPlain("الخيار الأول؛ والخيار الثاني");
        assertValidPlain("كبسة، مندي، ومظبي");
        assertValidPlain("«لقمة» و \"CheesyPal\"");
        assertValidPlain("السعر (شامل الضريبة) — ٢٥ ر.س");
        assertValidPlain("ملاحظات: لطيف!");
        assertValidPlain("البريد: test@example.com");
        assertValidPlain("نسبة 50% خصم");

        assertThat(validator.validate(new NameOnlyRequest("كبسة، مندي"))).isEmpty();
        assertThat(validator.validate(new NameOnlyRequest("متاح؟"))).isEmpty();
        assertThat(ArabicSafeStringUtils.isAllowedBilingualText("أ؛ ب، ج؟")).isTrue();
    }

    @Test
    void acceptsDashQuoteAndCurrencyPunctuation() {
        assertValidPlain("ساندويتش - حجم كبير");
        assertValidPlain("عرض 'اليوم' فقط");
        assertValidPlain("١٢٫٥٠ ر.س"); // Arabic decimal separator ٫ (U+066B) may be OTHER_PUNCTUATION
        assertValidPlain("Price: 12.50 SAR");
        assertValidPlain("الإجمالي ≈ 100");
    }

    // -------------------------------------------------------------------------
    // Arabic numerals
    // -------------------------------------------------------------------------

    @Test
    void acceptsArabicIndicNumerals() {
        // Add validation tests for Arabic numerals.
        // Eastern Arabic-Indic digits ٠-٩ (U+0660–U+0669)
        assertThat(ArabicSafeStringUtils.isArabicIndicDigit('٠')).isTrue();
        assertThat(ArabicSafeStringUtils.isArabicIndicDigit('٩')).isTrue();
        assertThat(ArabicSafeStringUtils.isArabicIndicDigit('٥')).isTrue();
        assertThat(ArabicSafeStringUtils.isWesternDigit('5')).isTrue();
        assertThat(ArabicSafeStringUtils.isArabicIndicDigit('5')).isFalse();

        assertValidPlain("طلب رقم ١٢٣٤٥");
        assertValidPlain("الطابق ٣");
        assertValidPlain("٠١٢٣٤٥٦٧٨٩");
        assertValidPlain("الكمية: ٧ قطع");

        assertThat(validator.validate(new NameOnlyRequest("طلب رقم ٥٥"))).isEmpty();
        assertThat(validator.validate(new NameOnlyRequest("٠١٢٣٤٥٦٧٨٩"))).isEmpty();
    }

    @Test
    void acceptsExtendedArabicIndicNumerals() {
        // Extended Arabic-Indic digits ۰-۹ (U+06F0–U+06F9)
        char extendedFive = '\u06F5';
        assertThat(ArabicSafeStringUtils.isArabicIndicDigit(extendedFive)).isTrue();
        assertValidPlain("رقم \u06F1\u06F2\u06F3");
        assertThat(validator.validate(new NameOnlyRequest("رقم \u06F0\u06F9"))).isEmpty();
    }

    @Test
    void acceptsMixedWesternAndArabicIndicNumerals() {
        assertValidPlain("Order 42 / طلب ٤٢");
        assertValidPlain("SKU-100-أ");
        assertValidPlain("الطاولة 7 والطلب ٧");
        assertThat(ArabicSafeStringUtils.isAllowedBilingualText("Mix 123 و ٤٥٦")).isTrue();
    }

    // -------------------------------------------------------------------------
    // Mixed Arabic/English text
    // -------------------------------------------------------------------------

    @Test
    void acceptsMixedArabicAndEnglishText() {
        // Add validation tests for mixed Arabic/English text.
        assertValidPlain("SHabab / شباب");
        assertValidPlain("SH’Hala - شَّهالة");
        assertValidPlain("CheesyPal (تشيزي بال)");
        assertValidPlain("Luqma لقمة");
        assertValidPlain("Ikal إكال Foods");
        assertValidPlain("Drive-through / طلب من السيارة");
        assertValidPlain("Kabsa لحم with rice");
        assertValidPlain("وصف: Premium burger with جبنة شيدر");

        assertThat(ArabicSafeStringUtils.describeScriptMix("شباب SHabab")).isEqualTo("arabic+latin");
        assertThat(ArabicSafeStringUtils.describeScriptMix("CheesyPal")).isEqualTo("latin");
        assertThat(ArabicSafeStringUtils.describeScriptMix("لقمة")).isEqualTo("arabic");

        Set<ConstraintViolation<BilingualContentRequest>> violations = validator.validate(
                new BilingualContentRequest(
                        "تشيزي بال",
                        "CheesyPal",
                        "برجر لحم مع جبنة — Premium beef burger",
                        "Premium beef burger with cheese — برجر لحم"));
        assertThat(violations).isEmpty();
    }

    @Test
    void acceptsMixedArabicEnglishWithPunctuationAndNumerals() {
        assertValidPlain("Combo #3 — كومبو ٣ (٢+١)");
        assertValidPlain("WhatsApp: +966 50 000 0000 / واتساب");
        assertValidPlain("SKU: MENU-١٢ / en-AR");
        assertThat(validator.validate(new NameOnlyRequest("Combo #3 — كومبو ٣"))).isEmpty();
    }

    @Test
    void mixedText_lowerCaseLatinOnlyPreservesArabicSpelling() {
        assertThat(ArabicSafeStringUtils.lowerCaseLatinOnly("IKAL إكال SHabab"))
                .isEqualTo("ikal إكال shabab");
        assertThat(ArabicSafeStringUtils.normalizeWhitespace("  SHabab   /   شباب  "))
                .isEqualTo("SHabab / شباب");
    }

    // -------------------------------------------------------------------------
    // Cross-cutting: must not reject Arabic; Bean Validation parity
    // -------------------------------------------------------------------------

    @Test
    void beanValidation_acceptsAllFiveContentCategoriesOnNameField() {
        assertThat(validator.validate(new NameOnlyRequest("محمد"))).isEmpty(); // names
        assertThat(validator.validate(new NameOnlyRequest("وصف قصير للمنتج"))).isEmpty(); // description-like
        assertThat(validator.validate(new NameOnlyRequest("متاح؟ نعم؛"))).isEmpty(); // punctuation
        assertThat(validator.validate(new NameOnlyRequest("رقم ٥"))).isEmpty(); // numerals
        assertThat(validator.validate(new NameOnlyRequest("Luqma لقمة"))).isEmpty(); // mixed
    }

    @Test
    void doesNotRejectArabicCharactersAcrossValidators() {
        String arabic = "إكال للأغذية ١٢٣؟";
        assertThat(ArabicSafeStringUtils.containsArabicScript(arabic)).isTrue();
        assertThat(ArabicSafeStringUtils.isAllowedBilingualText(arabic)).isTrue();
        assertThat(ArabicSafeStringUtils.isSafePlainText(arabic)).isTrue();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText(arabic)).isTrue();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText(arabic, 100))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.NONE);
        assertThat(validator.validate(new NameOnlyRequest(arabic))).isEmpty();
    }

    @Test
    void codePointLength_countsArabicNamesAndDescriptionsCorrectly() {
        // Surrogate-safe: pure Arabic BMP + mixed
        assertThat(ArabicSafeStringUtils.codePointLength("إكال")).isEqualTo(4);
        assertThat(ArabicSafeStringUtils.codePointLength("لقمة Luqma")).isEqualTo(10);
        assertThat(ArabicSafeStringUtils.isWithinMaxCodePoints("محمد", 4)).isTrue();
        assertThat(ArabicSafeStringUtils.isWithinMaxCodePoints("محمد", 3)).isFalse();
    }

    // -------------------------------------------------------------------------
    // helpers
    // -------------------------------------------------------------------------

    private static void assertValidPlain(String value) {
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText(value))
                .as("isValidArabicSafePlainText(%s)", value)
                .isTrue();
        assertThat(ArabicSafeStringUtils.isAllowedBilingualText(value))
                .as("isAllowedBilingualText(%s)", value)
                .isTrue();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText(value, 2000))
                .as("validateArabicSafePlainText(%s)", value)
                .isEqualTo(ArabicSafeStringUtils.FailureReason.NONE);
    }
}
