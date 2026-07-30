package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ContactMessageBodyTest {

    private static final UUID COMPANY_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Instant SUBMITTED_AT = Instant.parse("2026-07-15T08:00:00Z");

    @Test
    void preservesMessageBodyExactlyAsEntered() {
        assertThat(contactMessage("  Please contact me  ").getMessageBody())
                .isEqualTo("  Please contact me  ");
    }

    @Test
    void supportsArabicMessageBodyAsSingleLanguageUserGeneratedText() {
        assertThat(contactMessage("  أحتاج إلى المساعدة بشأن طلبي  ").getMessageBody())
                .isEqualTo("  أحتاج إلى المساعدة بشأن طلبي  ");
    }

    @Test
    void rejectsBlankMessageBody() {
        assertThatThrownBy(() -> contactMessage("   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("messageBody is required");
    }

    @Test
    void acceptsMaximumLengthAndRejectsLongerMessageBody() {
        assertThat(contactMessage("a".repeat(5000)).getMessageBody()).hasSize(5000);
        assertThatThrownBy(() -> contactMessage("a".repeat(5001)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("messageBody is invalid");
    }

    @Test
    void rejectsUnsafeHtmlAndControlCharacters() {
        assertThatThrownBy(() -> contactMessage("<script>alert(1)</script>"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("messageBody is invalid");
        assertThatThrownBy(() -> contactMessage("Hello\u0000world"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("messageBody is invalid");
    }

    private static ContactMessage contactMessage(String messageBody) {
        return new ContactMessage(COMPANY_ID, "Ahmed", null, "+966501234567",
                null, messageBody, SUBMITTED_AT);
    }
}
