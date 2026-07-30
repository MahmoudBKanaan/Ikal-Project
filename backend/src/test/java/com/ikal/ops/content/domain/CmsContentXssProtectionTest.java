package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CmsContentXssProtectionTest {

    @Test
    void rejectsExecutableMarkupFromEveryPlainTextCmsSurface() {
        assertThatThrownBy(() -> new Page(
                        "about", "<script>alert(1)</script>", "من نحن", PageType.ABOUT))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleEn is invalid");
        assertThatThrownBy(() -> new Banner(
                        null, "Title", "<img src=x onerror=alert(1)>", "file-1", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleAr is invalid");
        assertThatThrownBy(() -> new FAQ(
                        "javascript:alert(1)", "السؤال", "Answer", "الإجابة", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("questionEn is invalid");
        assertThatThrownBy(() -> new LegalDocument(
                        LegalDocumentType.PRIVACY_POLICY, "1.0", "Title",
                        "<iframe src=evil></iframe>", "Body", "النص"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleAr is invalid");
    }

    @Test
    void sanitizesScriptsHandlersEmbedsAndExecutableUrisFromAllRichCmsFields() {
        String unsafeEnglish = """
                <p onclick="steal()">Safe English</p>
                <a href="javascript:alert(1)">unsafe link</a>
                <script>alert(document.cookie)</script>
                """;
        String unsafeArabic = """
                <p>محتوى عربي آمن</p>
                <img src="x" onerror="steal()">
                <iframe src="https://evil.example"></iframe>
                """;

        ContentBlock block = new ContentBlock(
                UUID.randomUUID(), "xss", unsafeEnglish, unsafeArabic,
                ContentBlockType.RICH_TEXT, 0);
        FAQ faq = new FAQ("Question", "السؤال", unsafeEnglish, unsafeArabic, 0);
        LegalDocument legalDocument = new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY, "1.0", "Title", "العنوان",
                unsafeEnglish, unsafeArabic);

        assertSanitized(block.getContentEn(), block.getContentAr());
        assertSanitized(faq.getAnswerEn(), faq.getAnswerAr());
        assertSanitized(legalDocument.getBodyEn(), legalDocument.getBodyAr());
    }

    @Test
    void everyRichCmsEntitySanitizesAgainAtPersistenceBoundary() throws Exception {
        assertPersistenceCallbacks(ContentBlock.class, "sanitizeContentForPersistence");
        assertPersistenceCallbacks(FAQ.class, "sanitizeAnswersForPersistence");
        assertPersistenceCallbacks(LegalDocument.class, "sanitizeBodiesForPersistence");
    }

    private static void assertSanitized(String english, String arabic) {
        assertThat(english)
                .contains("Safe English")
                .doesNotContainIgnoringCase("onclick", "javascript:", "script", "document.cookie");
        assertThat(arabic)
                .contains("محتوى عربي آمن")
                .doesNotContainIgnoringCase("onerror", "iframe", "evil.example", "steal");
    }

    private static void assertPersistenceCallbacks(Class<?> type, String methodName)
            throws Exception {
        Method method = type.getDeclaredMethod(methodName);
        assertThat(method.getAnnotation(PrePersist.class)).isNotNull();
        assertThat(method.getAnnotation(PreUpdate.class)).isNotNull();
    }
}
