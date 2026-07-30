package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ArabicContactMessageTest {

    private static final UUID COMPANY_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Instant SUBMITTED_AT = Instant.parse("2026-07-15T08:00:00Z");

    @Test
    void preservesArabicSenderSubjectAndMultilineMessageWithoutBilingualDuplication() {
        String body = "السلام عليكم،\nأحتاج إلى المساعدة بشأن طلبي رقم ١٢٣.\nشكرًا لكم.";

        ContactMessage message = new ContactMessage(
                COMPANY_ID,
                "  أَحْمَد القَحْطاني  ",
                null,
                "+٩٦٦ ٥٠ ١٢٣ ٤٥٦٧",
                "  استفسار عن الطلب  ",
                "  " + body + "  ",
                "/ar/contact",
                "IKAL_PUBLIC_APP",
                SUBMITTED_AT);

        assertThat(message.getSenderName()).isEqualTo("أَحْمَد القَحْطاني");
        assertThat(message.getSenderPhone()).isEqualTo("+٩٦٦ ٥٠ ١٢٣ ٤٥٦٧");
        assertThat(message.getSubject()).isEqualTo("  استفسار عن الطلب  ");
        assertThat(message.getMessageBody()).isEqualTo("  " + body + "  ");
        assertThat(message.getSourcePage()).isEqualTo("/ar/contact");
        assertThat(message.getStatus()).isEqualTo(ContactMessageStatus.NEW);
    }

    @Test
    void acceptsArabicTextAtFiveThousandUnicodeCodePointBoundary() {
        String maximumArabicBody = "م".repeat(5000);

        assertThat(contactMessage(maximumArabicBody).getMessageBody())
                .hasSize(5000)
                .isEqualTo(maximumArabicBody);
    }

    @Test
    void rejectsArabicTextBeyondFiveThousandUnicodeCodePoints() {
        assertThatThrownBy(() -> contactMessage("م".repeat(5001)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("messageBody is invalid");
    }

    @Test
    void ArabicTextRemainsSingleUserGeneratedFieldRatherThanLanguagePair() {
        assertThat(ContactMessage.class.getDeclaredFields())
                .extracting(field -> field.getName())
                .contains("messageBody")
                .doesNotContain("messageBodyAr", "messageBodyEn", "messageAr", "messageEn");
    }

    private static ContactMessage contactMessage(String body) {
        return new ContactMessage(COMPANY_ID, "سارة", null, "+۹۶۶ ۵۰ ۱۲۳ ۴۵۶۷",
                null, body, "/ar/contact", null, SUBMITTED_AT);
    }
}
