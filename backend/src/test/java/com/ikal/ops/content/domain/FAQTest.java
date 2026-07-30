package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class FAQTest {

    @Test
    void createsActiveOrderedBilingualFaq() {
        FAQ faq = new FAQ(
                "  Where do you deliver?  ", "  أين تقومون بالتوصيل؟  ",
                "<p>We deliver throughout Riyadh.</p>",
                "<p>نقوم بالتوصيل في جميع أنحاء الرياض.</p>", 2);

        assertThat(faq.getQuestionEn()).isEqualTo("Where do you deliver?");
        assertThat(faq.getQuestionAr()).isEqualTo("أين تقومون بالتوصيل؟");
        assertThat(faq.getAnswerEn()).contains("Riyadh", "<p>");
        assertThat(faq.getAnswerAr()).contains("الرياض", "<p>");
        assertThat(faq.getSortOrder()).isEqualTo(2);
        assertThat(faq.getStatus()).isEqualTo(FAQStatus.ACTIVE);
    }

    @Test
    void sanitizesRichTextAnswersAndPreservesArabic() {
        FAQ faq = new FAQ(
                "Can I order online?", "هل يمكنني الطلب عبر الإنترنت؟",
                "<p onclick=\"bad()\">Yes</p><script>alert(1)</script>",
                "<p>نعم، عبر تطبيق إكال</p><iframe src=\"evil\"></iframe>", 0);

        assertThat(faq.getAnswerEn())
                .contains("Yes").doesNotContainIgnoringCase("onclick", "script", "alert");
        assertThat(faq.getAnswerAr())
                .contains("تطبيق إكال").doesNotContainIgnoringCase("iframe", "evil");
    }

    @Test
    void rejectsInvalidQuestionsAnswersAndOrdering() {
        assertThatThrownBy(() -> faq(" ", "السؤال", "Answer", "الإجابة", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("questionEn is required");
        assertThatThrownBy(() -> faq("Question", " ", "Answer", "الإجابة", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("questionAr is required");
        assertThatThrownBy(() -> faq(
                        "<script>x</script>", "السؤال", "Answer", "الإجابة", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("questionEn is invalid");
        assertThatThrownBy(() -> faq("Question", "السؤال", " ", "الإجابة", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("answerEn is required");
        assertThatThrownBy(() -> faq(
                        "Question", "السؤال", "Answer", "<script>x</script>", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("answerAr is required");
        assertThatThrownBy(() -> faq("Question", "السؤال", "Answer", "الإجابة", -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sortOrder must be non-negative");
    }

    @Test
    void enforcesDatabaseLengthForEnglishAndArabicQuestions() {
        FAQ faq = faq(
                "E".repeat(1000), "ع".repeat(1000), "Answer", "الإجابة", 0);

        assertThat(faq.getQuestionEn()).hasSize(1000);
        assertThat(faq.getQuestionAr()).hasSize(1000);
        assertThatThrownBy(() -> faq(
                        "E".repeat(1001), "السؤال", "Answer", "الإجابة", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("questionEn is invalid");
        assertThatThrownBy(() -> faq(
                        "Question", "ع".repeat(1001), "Answer", "الإجابة", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("questionAr is invalid");
    }

    @Test
    void rejectedBilingualUpdateDoesNotPartiallyReplaceFaqFields() {
        FAQ faq = faq(
                "Original question", "السؤال الأصلي",
                "<p>Original answer</p>", "<p>الإجابة الأصلية</p>", 0);

        assertThatThrownBy(() -> faq.update(
                        "Changed question", "سؤال محدث",
                        "<p>Changed answer</p>", "<script>unsafe()</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("answerAr is required");

        assertThat(faq.getQuestionEn()).isEqualTo("Original question");
        assertThat(faq.getQuestionAr()).isEqualTo("السؤال الأصلي");
        assertThat(faq.getAnswerEn()).contains("Original answer");
        assertThat(faq.getAnswerAr()).contains("الإجابة الأصلية");
    }

    @Test
    void updatesContentOrderAndLifecycle() {
        FAQ faq = faq("Question", "السؤال", "Answer", "الإجابة", 0);

        faq.update("Updated question", "سؤال محدث", "<p>Updated answer</p>", "<p>إجابة محدثة</p>");
        faq.changeSortOrder(5);
        faq.deactivate("temporarily hidden");

        assertThat(faq.getQuestionEn()).isEqualTo("Updated question");
        assertThat(faq.getQuestionAr()).isEqualTo("سؤال محدث");
        assertThat(faq.getAnswerAr()).contains("إجابة محدثة");
        assertThat(faq.getSortOrder()).isEqualTo(5);
        assertThat(faq.getStatus()).isEqualTo(FAQStatus.INACTIVE);
        assertThatThrownBy(() -> faq.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is required");
        faq.activate();
        assertThat(faq.getStatus()).isEqualTo(FAQStatus.ACTIVE);
    }

    @Test
    void usesSkbJpaMappingAndProtectedConstructor() throws Exception {
        assertThat(FAQ.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(FAQ.class.getAnnotation(Table.class).name()).isEqualTo("faqs");
        Constructor<FAQ> constructor = FAQ.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("questionEn", "question_en", false);
        assertField("questionAr", "question_ar", false);
        assertField("answerEn", "answer_en", false);
        assertField("answerAr", "answer_ar", false);
        assertThat(field("questionEn").getAnnotation(Column.class).length()).isEqualTo(1000);
        assertThat(field("questionAr").getAnnotation(Column.class).length()).isEqualTo(1000);
        assertThat(field("answerEn").getAnnotation(Column.class).columnDefinition())
                .isEqualTo("TEXT");
        assertThat(field("answerAr").getAnnotation(Column.class).columnDefinition())
                .isEqualTo("TEXT");
        assertField("sortOrder", "sort_order", false);
        assertField("status", "status", false);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static FAQ faq(
            String questionEn, String questionAr, String answerEn, String answerAr, Integer order) {
        return new FAQ(questionEn, questionAr, answerEn, answerAr, order);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return FAQ.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
