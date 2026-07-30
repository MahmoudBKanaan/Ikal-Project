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
 * Tests that plain-text validation rejects control characters and unsafe HTML/script where not
 * allowed (SKB §8.7).
 *
 * <p><strong>Add tests rejecting control characters and unsafe HTML where not allowed.</strong>
 *
 * <p>Covers:
 *
 * <ul>
 *   <li>{@link TextControlCharacterRules} / {@link NoControlCharacters} — control character rejection
 *   <li>{@link DangerousHtmlDetection} — unsafe HTML/script detection on plain text
 *   <li>{@link ArabicSafeStringUtils} / {@link ArabicSafeText} — combined plain-text gate
 *   <li>Trusted rich text uses {@link RichTextSanitizer} (sanitize, not “accept raw XSS”)
 *   <li>Arabic / bilingual safe text is still accepted
 * </ul>
 */
@Tag("unit")
class ControlCharactersAndUnsafeHtmlRejectionTest {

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

    /** Plain-text name-style field: no controls, no dangerous HTML. */
    static class PlainTextRequest {
        @NoControlCharacters
        @ArabicSafeText(maxCodePoints = 200)
        String name;

        PlainTextRequest(String name) {
            this.name = name;
        }
    }

    /** Multiline note: controls still reject null-byte; newlines allowed only on @NoControlCharacters. */
    static class MultilineNoteRequest {
        @NoControlCharacters(allowNewlines = true)
        String note;

        MultilineNoteRequest(String note) {
            this.note = note;
        }
    }

    // -------------------------------------------------------------------------
    // Control characters — reject where not allowed
    // -------------------------------------------------------------------------

    @Test
    void rejectsAsciiControlCharactersInPlainText() {
        // Add tests rejecting control characters and unsafe HTML where not allowed.
        assertControlRejected("a\nb");
        assertControlRejected("a\rb");
        assertControlRejected("a\r\nb");
        assertControlRejected("a\tb");
        assertControlRejected("a\u0000b");
        assertControlRejected("a\u0001b");
        assertControlRejected("a\u001Fb");
        assertControlRejected("a\u007Fb"); // DEL
        assertControlRejected("a\u0085b"); // NEL (C1)
        assertControlRejected("name\u0000");
    }

    @Test
    void rejectsControlCharactersViaBeanValidation() {
        assertThat(validator.validate(new PlainTextRequest("Bad\nName"))).isNotEmpty();
        assertThat(validator.validate(new PlainTextRequest("Bad\tName"))).isNotEmpty();
        assertThat(validator.validate(new PlainTextRequest("Bad\u0000Name"))).isNotEmpty();
        assertThat(validator.validate(new PlainTextRequest("Display\r\nName"))).isNotEmpty();

        Set<ConstraintViolation<PlainTextRequest>> violations =
                validator.validate(new PlainTextRequest("x\ny"));
        assertThat(violations).isNotEmpty();
        assertThat(violations)
                .anyMatch(v -> v.getPropertyPath().toString().equals("name"));
    }

    @Test
    void rejectsControlCharactersEmbeddedInArabicText() {
        assertControlRejected("اسم\nعربي");
        assertControlRejected("شركة\u0000إكال");
        assertControlRejected("لقمة\tالوصف");
        assertThat(validator.validate(new PlainTextRequest("محمد\nالعسيري"))).isNotEmpty();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText("وصف\u0001", 100))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.CONTROL_CHARACTERS);
    }

    @Test
    void noControlCharacters_allowsNewlinesOnlyWhenConfigured_stillRejectsOtherControls() {
        assertThat(TextControlCharacterRules.hasNoDisallowedControlCharacters("line1\nline2", true, false))
                .isTrue();
        assertThat(TextControlCharacterRules.hasNoDisallowedControlCharacters("a\u0000b", true, false))
                .isFalse();
        assertThat(TextControlCharacterRules.hasNoDisallowedControlCharacters("a\tb", true, false))
                .isFalse();

        assertThat(validator.validate(new MultilineNoteRequest("line1\nline2"))).isEmpty();
        assertThat(validator.validate(new MultilineNoteRequest("line1\u0000line2"))).isNotEmpty();

        // @ArabicSafeText still rejects newlines (plain-text single-line safety by default)
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText("line1\nline2")).isFalse();
    }

    @Test
    void noControlCharactersValidator_rejectsTabAndNullByteByDefault() {
        NoControlCharactersValidator unit = new NoControlCharactersValidator();
        unit.initialize(noControlAnnotation(false, false));

        assertThat(unit.isValid("ok text", null)).isTrue();
        assertThat(unit.isValid("a\tb", null)).isFalse();
        assertThat(unit.isValid("a\nb", null)).isFalse();
        assertThat(unit.isValid("a\u0000b", null)).isFalse();
        assertThat(unit.isValid(null, null)).isTrue();
    }

    // -------------------------------------------------------------------------
    // Unsafe HTML / script — reject where not allowed (plain text)
    // -------------------------------------------------------------------------

    @Test
    void rejectsScriptTagsAndClosuresOnPlainText() {
        // Add tests rejecting control characters and unsafe HTML where not allowed.
        assertUnsafeHtmlRejected("<script>alert(1)</script>");
        assertUnsafeHtmlRejected("<SCRIPT src=//evil></SCRIPT>");
        assertUnsafeHtmlRejected("prefix </script> suffix");
        assertUnsafeHtmlRejected("<script type=\"text/javascript\">x</script>");
    }

    @Test
    void rejectsDangerousUriSchemesOnPlainText() {
        assertUnsafeHtmlRejected("javascript:alert(1)");
        assertUnsafeHtmlRejected("JAVASCRIPT:void(0)");
        assertUnsafeHtmlRejected("vbscript:msgbox(1)");
        assertUnsafeHtmlRejected("data:text/html,<h1>x</h1>");
        assertUnsafeHtmlRejected("Click me javascript:alert(document.cookie)");
    }

    @Test
    void rejectsEmbeddedDocumentTagsEventHandlersAndImgOnerrorOnPlainText() {
        assertUnsafeHtmlRejected("<iframe src=//evil></iframe>");
        assertUnsafeHtmlRejected("<object data=x></object>");
        assertUnsafeHtmlRejected("<embed src=x>");
        assertUnsafeHtmlRejected("<svg onload=alert(1)>");
        assertUnsafeHtmlRejected("<form action=javascript:x>");
        assertUnsafeHtmlRejected("<style>body{}</style>");
        assertUnsafeHtmlRejected("<link rel=stylesheet href=x>");
        assertUnsafeHtmlRejected("<meta http-equiv=refresh content=0>");
        assertUnsafeHtmlRejected("<base href=//evil>");
        assertUnsafeHtmlRejected("<img src=x onerror=alert(1)>");
        assertUnsafeHtmlRejected("onclick=alert(1)");
        assertUnsafeHtmlRejected("onerror=steal()");
        assertUnsafeHtmlRejected("onmouseover=alert(1)");
    }

    @Test
    void rejectsUnsafeHtmlViaBeanValidationAndArabicSafeUtils() {
        assertThat(validator.validate(new PlainTextRequest("<script>x</script>"))).isNotEmpty();
        assertThat(validator.validate(new PlainTextRequest("javascript:alert(1)"))).isNotEmpty();
        assertThat(validator.validate(new PlainTextRequest("<iframe src=x>"))).isNotEmpty();
        assertThat(validator.validate(new PlainTextRequest("<img src=x onerror=alert(1)>"))).isNotEmpty();

        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText("<script>", 100))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.DANGEROUS_MARKUP);
        assertThat(ArabicSafeStringUtils.isSafePlainText("onclick=x")).isFalse();
        assertThat(ArabicSafeStringUtils.containsDangerousMarkup("<object data=x>")).isTrue();
    }

    @Test
    void rejectsUnsafeHtmlEmbeddedInArabicOrMixedPlainText() {
        assertUnsafeHtmlRejected("وصف <script>alert(1)</script> المنتج");
        assertUnsafeHtmlRejected("Name javascript:alert(1) اسم");
        assertUnsafeHtmlRejected("لقمة <iframe src=x>");
        assertThat(validator.validate(new PlainTextRequest("شباب <script>x</script>"))).isNotEmpty();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText("إكال onerror=x", 100))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.DANGEROUS_MARKUP);
    }

    @Test
    void dangerousHtmlClassificationAndFirstMatchSupportRejectionDiagnostics() {
        assertThat(DangerousHtmlDetection.classify("<script>x"))
                .isEqualTo(DangerousHtmlDetection.ThreatCategory.SCRIPT_TAG);
        assertThat(DangerousHtmlDetection.classify("javascript:x"))
                .isEqualTo(DangerousHtmlDetection.ThreatCategory.DANGEROUS_URI_SCHEME);
        assertThat(DangerousHtmlDetection.classify("onclick=x"))
                .isEqualTo(DangerousHtmlDetection.ThreatCategory.EVENT_HANDLER);
        assertThat(DangerousHtmlDetection.findFirstDangerousMatch("<iframe src=x>"))
                .isPresent()
                .get()
                .asString()
                .containsIgnoringCase("iframe");
        assertThat(DangerousHtmlDetection.findFirstDangerousMatch("safe arabic شركة")).isEmpty();
    }

    // -------------------------------------------------------------------------
    // Where allowed / not allowed boundaries
    // -------------------------------------------------------------------------

    @Test
    void allowsSafePlainTextIncludingArabicAndBenignMarkupMentions() {
        // Not every angle bracket is rejected — only known dangerous patterns.
        assertPlainTextAllowed("شركة إكال للأغذية");
        assertPlainTextAllowed("كبسة - Kabsa 12.50 SAR");
        assertPlainTextAllowed("SHabab / شباب");
        assertPlainTextAllowed("Hello <b>world</b>"); // simple non-executable mention
        assertPlainTextAllowed("لقمة");
        assertThat(validator.validate(new PlainTextRequest("تشيزي بال"))).isEmpty();
        assertThat(validator.validate(new PlainTextRequest("Luqma لقمة"))).isEmpty();
        assertThat(DangerousHtmlDetection.isSafeFromDangerousHtml("safe text")).isTrue();
    }

    @Test
    void trustedRichText_sanitizesUnsafeHtmlRatherThanAcceptingRawXss() {
        // Where HTML is allowed (trusted CMS), still must not leave executable script intact.
        String dirty = "<p>مرحبا</p><script>alert(1)</script><img src=x onerror=alert(1)>";
        String clean = RichTextSanitizer.sanitizeCmsHtml(dirty);

        assertThat(clean).contains("مرحبا");
        assertThat(clean.toLowerCase()).doesNotContain("<script");
        assertThat(clean.toLowerCase()).doesNotContain("onerror");
        // Raw dirty input remains dangerous for plain-text validators
        assertThat(DangerousHtmlDetection.containsDangerousHtml(dirty)).isTrue();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText(dirty)).isFalse();
    }

    @Test
    void combinedFailureReasons_preferControlCharactersThenDangerousMarkup() {
        // Control characters checked before markup in validateArabicSafePlainText
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText("a\n<script>", 100))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.CONTROL_CHARACTERS);
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText("<script>only</script>", 100))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.DANGEROUS_MARKUP);
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText("safe", 100))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.NONE);
    }

    @Test
    void nullAndEmptyAreNotRejectedAsControlsOrUnsafeHtml() {
        assertThat(TextControlCharacterRules.hasNoControlCharacters(null)).isTrue();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml(null)).isFalse();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("")).isFalse();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText(null)).isTrue();
        assertThat(validator.validate(new PlainTextRequest(null))).isEmpty();
    }

    // -------------------------------------------------------------------------
    // helpers
    // -------------------------------------------------------------------------

    private static void assertControlRejected(String value) {
        assertThat(TextControlCharacterRules.hasNoControlCharacters(value))
                .as("hasNoControlCharacters(%s)", printable(value))
                .isFalse();
        assertThat(ArabicSafeStringUtils.isSafePlainText(value))
                .as("isSafePlainText(%s)", printable(value))
                .isFalse();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText(value))
                .as("isValidArabicSafePlainText(%s)", printable(value))
                .isFalse();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText(value, 500))
                .as("validate reason for %s", printable(value))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.CONTROL_CHARACTERS);
    }

    private static void assertUnsafeHtmlRejected(String value) {
        assertThat(DangerousHtmlDetection.containsDangerousHtml(value))
                .as("containsDangerousHtml(%s)", value)
                .isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousMarkup(value)).isTrue();
        assertThat(DangerousHtmlDetection.isSafeFromDangerousHtml(value)).isFalse();
        assertThat(ArabicSafeStringUtils.containsDangerousMarkup(value)).isTrue();
        assertThat(ArabicSafeStringUtils.isSafePlainText(value)).isFalse();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText(value)).isFalse();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText(value, 500))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.DANGEROUS_MARKUP);
    }

    private static void assertPlainTextAllowed(String value) {
        assertThat(TextControlCharacterRules.hasNoControlCharacters(value)).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml(value)).isFalse();
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText(value)).isTrue();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText(value, 500))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.NONE);
    }

    private static String printable(String value) {
        if (value == null) {
            return "null";
        }
        return value
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                .replace("\u0000", "\\0");
    }

    private static NoControlCharacters noControlAnnotation(boolean allowNewlines, boolean allowTabs) {
        return new NoControlCharacters() {
            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return NoControlCharacters.class;
            }

            @Override
            public String message() {
                return "{validation.no_control_characters}";
            }

            @Override
            public Class<?>[] groups() {
                return new Class<?>[0];
            }

            @Override
            public Class<? extends jakarta.validation.Payload>[] payload() {
                return new Class[0];
            }

            @Override
            public boolean allowNewlines() {
                return allowNewlines;
            }

            @Override
            public boolean allowTabs() {
                return allowTabs;
            }
        };
    }
}
