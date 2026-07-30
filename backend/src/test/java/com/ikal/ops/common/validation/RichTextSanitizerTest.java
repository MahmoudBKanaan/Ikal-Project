package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for reusable rich-text sanitizer for trusted CMS fields (SKB §8.7, §23.2).
 *
 * <p><strong>Add reusable rich-text sanitizer for trusted CMS fields.</strong>
 */
@Tag("unit")
class RichTextSanitizerTest {

    @Test
    void sanitize_removesScriptAndEventHandlers() {
        String dirty = "<p>Hello</p><script>alert(1)</script><img src=x onerror=alert(1)>";
        String clean = RichTextSanitizer.sanitize(dirty);

        assertThat(clean).doesNotContainIgnoringCase("script");
        assertThat(clean).doesNotContainIgnoringCase("onerror");
        assertThat(clean).doesNotContainIgnoringCase("alert");
        assertThat(clean).contains("Hello");
    }

    @Test
    void sanitize_removesJavascriptUriLinks() {
        String dirty = "<a href=\"javascript:alert(1)\">click</a><a href=\"https://ikal.sa\">ok</a>";
        String clean = RichTextSanitizer.sanitizeCmsHtml(dirty);

        assertThat(clean).doesNotContainIgnoringCase("javascript");
        assertThat(clean).contains("https://ikal.sa");
        assertThat(clean).contains("ok");
    }

    @Test
    void sanitize_preservesArabicContentInAllowedTags() {
        String html = "<p><strong>شركة إكال</strong> تقدم <em>كبسة</em> لذيذة</p>";
        String clean = RichTextSanitizer.sanitize(html, RichTextSanitizer.Profile.CMS);

        assertThat(clean).contains("شركة إكال");
        assertThat(clean).contains("كبسة");
        assertThat(clean).contains("<p>");
    }

    @Test
    void sanitize_basicProfile_stripsLinksAndImages() {
        String html = "<p>x</p><a href=\"https://ikal.sa\">site</a><img src=\"https://cdn.example/a.png\" alt=\"a\">";
        String basic = RichTextSanitizer.sanitize(html, RichTextSanitizer.Profile.BASIC);

        assertThat(basic).contains("x");
        assertThat(basic).doesNotContain("<a");
        assertThat(basic).doesNotContain("<img");
        // Link text may remain as plain text depending on policy; image is removed.
        assertThat(basic).contains("site");
    }

    @Test
    void sanitize_linksProfile_allowsSafeLinks_notImages() {
        String html = "<p><a href=\"https://ikal.sa\">site</a></p><img src=\"https://cdn.example/a.png\">";
        String links = RichTextSanitizer.sanitize(html, RichTextSanitizer.Profile.LINKS);

        assertThat(links).contains("https://ikal.sa");
        assertThat(links).doesNotContain("<img");
    }

    @Test
    void sanitize_nullAndEmpty() {
        assertThat(RichTextSanitizer.sanitize(null)).isNull();
        assertThat(RichTextSanitizer.sanitize("")).isEmpty();
        assertThat(RichTextSanitizer.sanitizeCmsHtml(null)).isNull();
        assertThat(RichTextSanitizer.toPlainText(null)).isNull();
    }

    @Test
    void toPlainText_stripsTagsPreservesText() {
        String plain = RichTextSanitizer.toPlainText("<p>Hello <b>إكال</b></p>");
        assertThat(plain).contains("Hello");
        assertThat(plain).contains("إكال");
        assertThat(plain).doesNotContain("<p>");
        assertThat(plain).doesNotContain("<b>");
    }

    @Test
    void looksLikeHtml_heuristic() {
        assertThat(RichTextSanitizer.looksLikeHtml(null)).isFalse();
        assertThat(RichTextSanitizer.looksLikeHtml("plain text")).isFalse();
        assertThat(RichTextSanitizer.looksLikeHtml("<p>x</p>")).isTrue();
        assertThat(RichTextSanitizer.looksLikeHtml("a < b")).isFalse();
    }

    @Test
    void sanitize_removesIframeAndForm() {
        String dirty = "<div>safe</div><iframe src=\"//evil\"></iframe><form action=\"/x\"><input></form>";
        String clean = RichTextSanitizer.sanitizeCmsHtml(dirty);

        assertThat(clean).doesNotContainIgnoringCase("iframe");
        assertThat(clean).doesNotContainIgnoringCase("form");
        assertThat(clean).doesNotContainIgnoringCase("input");
        assertThat(clean).contains("safe");
    }

    @Test
    void sanitize_removesEncodedAndAlternativeExecutableUris() {
        String dirty = """
                <a href="jav&#x61;script:alert(1)">encoded</a>
                <a href="vbscript:msgbox(1)">vb</a>
                <a href="data:text/html,<script>alert(1)</script>">data</a>
                <a href="mailto:hello@ikal.sa">email</a>
                """;

        String clean = RichTextSanitizer.sanitizeCmsHtml(dirty);

        assertThat(clean)
                .doesNotContainIgnoringCase("javascript:", "vbscript:", "data:text/html", "alert")
                .contains("encoded", "vb", "data", "mailto:hello&#64;ikal.sa");
    }

    @Test
    void sanitize_removesStylesSvgMathAndEmbeddedObjects() {
        String dirty = """
                <p style="background:url(javascript:alert(1))">Visible</p>
                <svg><script>alert(2)</script><circle onload="alert(3)"/></svg>
                <math><mtext onclick="alert(4)">math</mtext></math>
                <object data="https://evil.example/payload"></object>
                <embed src="https://evil.example/payload">
                """;

        String clean = RichTextSanitizer.sanitizeCmsHtml(dirty);

        assertThat(clean).contains("Visible");
        assertThat(clean).doesNotContainIgnoringCase(
                "style=", "javascript", "<svg", "<math", "<object", "<embed", "onload", "onclick");
    }

    @Test
    void sanitize_preservesAllowedArabicListsAndTables() {
        String html = """
                <h2>سياسة الاستخدام</h2>
                <ol><li>الشرط الأول</li><li><strong>الشرط الثاني</strong></li></ol>
                <table><tbody><tr><th>البند</th><td>التفاصيل</td></tr></tbody></table>
                """;

        String clean = RichTextSanitizer.sanitizeCmsHtml(html);

        assertThat(clean)
                .contains("سياسة الاستخدام", "الشرط الأول", "الشرط الثاني", "البند", "التفاصيل")
                .contains("<ol>", "<li>", "<strong>", "<table>");
    }

    @Test
    void sanitize_handlesMalformedMarkupWithoutReintroducingExecutableContent() {
        String dirty = "<p>Before<script><img src=x onerror=alert(1)></p>After";

        String clean = RichTextSanitizer.sanitizeCmsHtml(dirty);

        assertThat(clean).contains("Before");
        assertThat(clean).doesNotContainIgnoringCase("<script", "onerror", "alert(1)");
    }
}
