package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ComplaintSnippetMaskerTest {
    @Test
    void masksEmailAndPhoneAndTruncatesFreeText() {
        String source = "Call +966501234567 or write guest@example.com about the delayed order "
                + "and extra private details that must never appear in the queue.";
        String snippet = ComplaintSnippetMasker.snippet(source);
        assertThat(snippet)
                .doesNotContain("501234567")
                .doesNotContain("guest@example.com")
                .contains("g***@example.com")
                .doesNotContain("never appear in the queue");
        assertThat(snippet.codePointCount(0, snippet.length()))
                .isLessThanOrEqualTo(ComplaintSnippetMasker.MAX_CODE_POINTS + 1);
    }

    @Test
    void keepsShortArabicTextWithoutInventingContent() {
        assertThat(ComplaintSnippetMasker.snippet("تأخر الطلب")).isEqualTo("تأخر الطلب");
    }
}
