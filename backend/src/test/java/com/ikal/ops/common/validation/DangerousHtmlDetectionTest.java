package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for reusable dangerous HTML/script detection utility (SKB §8.7).
 *
 * <p><strong>Add reusable dangerous HTML/script detection utility.</strong>
 */
@Tag("unit")
class DangerousHtmlDetectionTest {

    @Test
    void detectsScriptTags() {
        assertThat(DangerousHtmlDetection.containsDangerousHtml("<script>alert(1)</script>")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("<SCRIPT src=x></SCRIPT>")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("prefix </script> suffix")).isTrue();
        assertThat(DangerousHtmlDetection.classify("<script>x"))
                .isEqualTo(DangerousHtmlDetection.ThreatCategory.SCRIPT_TAG);
    }

    @Test
    void detectsDangerousUriSchemes() {
        assertThat(DangerousHtmlDetection.containsDangerousHtml("javascript:alert(1)")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("JAVASCRIPT:void(0)")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("vbscript:msgbox(1)")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("data:text/html,<h1>x</h1>")).isTrue();
        assertThat(DangerousHtmlDetection.classify("javascript:x"))
                .isEqualTo(DangerousHtmlDetection.ThreatCategory.DANGEROUS_URI_SCHEME);
    }

    @Test
    void detectsEmbeddedDocumentTagsAndEventHandlers() {
        assertThat(DangerousHtmlDetection.containsDangerousHtml("<iframe src=//evil>")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("<object data=x>")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("<embed src=x>")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("<svg onload=alert(1)>")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("<form action=javascript:x>")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("<style>body{}</style>")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("<img src=x onerror=alert(1)>")).isTrue();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("onclick=alert(1)")).isTrue();
        assertThat(DangerousHtmlDetection.classify("onclick=x"))
                .isEqualTo(DangerousHtmlDetection.ThreatCategory.EVENT_HANDLER);
    }

    @Test
    void allowsSafePlainTextIncludingArabicAndSimpleMarkupMentions() {
        assertThat(DangerousHtmlDetection.containsDangerousHtml(null)).isFalse();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("")).isFalse();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("شركة إكال للأغذية")).isFalse();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("كبسة - Kabsa 12.50 SAR")).isFalse();
        // Simple non-executable tag mention is not treated as a high-risk vector by this detector.
        assertThat(DangerousHtmlDetection.containsDangerousHtml("Hello <b>world</b>")).isFalse();
        assertThat(DangerousHtmlDetection.isSafeFromDangerousHtml("لقمة")).isTrue();
        assertThat(DangerousHtmlDetection.classify("safe text"))
                .isEqualTo(DangerousHtmlDetection.ThreatCategory.NONE);
    }

    @Test
    void findFirstDangerousMatch_returnsOptionalMatch() {
        assertThat(DangerousHtmlDetection.findFirstDangerousMatch("ok")).isEmpty();
        assertThat(DangerousHtmlDetection.findFirstDangerousMatch("<script>x"))
                .isPresent()
                .get()
                .asString()
                .containsIgnoringCase("script");
    }

    @Test
    void arabicSafeUtilsDelegatesToDangerousHtmlDetection() {
        String payload = "<iframe src=x>";
        assertThat(ArabicSafeStringUtils.containsDangerousMarkup(payload))
                .isEqualTo(DangerousHtmlDetection.containsDangerousHtml(payload))
                .isTrue();
        assertThat(ArabicSafeStringUtils.isSafePlainText(payload)).isFalse();
        assertThat(ArabicSafeStringUtils.validateArabicSafePlainText(payload, 100))
                .isEqualTo(ArabicSafeStringUtils.FailureReason.DANGEROUS_MARKUP);
    }

    @Test
    void containsDangerousMarkupAliasMatchesContainsDangerousHtml() {
        String sample = "vbscript:x";
        assertThat(DangerousHtmlDetection.containsDangerousMarkup(sample))
                .isEqualTo(DangerousHtmlDetection.containsDangerousHtml(sample));
    }
}
