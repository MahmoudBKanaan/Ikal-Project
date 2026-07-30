package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.validation.RichTextSanitizer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Guards SKB rule: Add reusable rich-text sanitizer for trusted CMS fields.
 *
 * <p>SKB §8.7 / §23.2 — rich text must be sanitized with an allowlist.
 */
@Tag("unit")
class RichTextSanitizerUtilityTest {

    private static final Path UTILITY = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "RichTextSanitizer.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path COMMON_README = Path.of("docs", "modules", "common", "README.md");
    private static final Path POM = Path.of("pom.xml");

    @Test
    void should_documentRichTextSanitizerUtility() throws IOException {
        String utility = Files.readString(UTILITY, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String readme = Files.readString(COMMON_README, StandardCharsets.UTF_8);

        assertThat(utility)
                .contains("Add reusable rich-text sanitizer for trusted CMS fields")
                .contains("sanitize(")
                .contains("sanitizeCmsHtml")
                .contains("toPlainText")
                .contains("Profile")
                .contains("org.owasp.html");

        assertThat(standards)
                .contains("### Rich-text sanitizer for trusted CMS fields (mandatory)")
                .contains("**Add reusable rich-text sanitizer for trusted CMS fields.**")
                .contains("RichTextSanitizer.sanitizeCmsHtml");

        assertThat(readme).contains("RichTextSanitizer");
    }

    @Test
    void should_declareOwaspHtmlSanitizerDependency() throws Exception {
        Document document = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(POM.toFile());
        NodeList dependencyNodes = document.getElementsByTagName("dependency");
        Set<String> coordinates = new HashSet<>();
        for (int i = 0; i < dependencyNodes.getLength(); i++) {
            Element dependency = (Element) dependencyNodes.item(i);
            String groupId = dependency.getElementsByTagName("groupId").item(0).getTextContent();
            String artifactId = dependency.getElementsByTagName("artifactId").item(0).getTextContent();
            coordinates.add(groupId + ":" + artifactId);
        }

        assertThat(coordinates)
                .contains("com.googlecode.owasp-java-html-sanitizer:owasp-java-html-sanitizer");
    }

    @Test
    void should_sanitizeUnsafeCmsHtmlWhileKeepingArabic() {
        String dirty = "<p>كبسة</p><script>evil()</script>";
        String clean = RichTextSanitizer.sanitizeCmsHtml(dirty);
        assertThat(clean).contains("كبسة");
        assertThat(clean).doesNotContainIgnoringCase("script");
        assertThat(clean).doesNotContain("evil");
    }
}
