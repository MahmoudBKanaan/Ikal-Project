package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ContactMessageSenderPhoneTest {

    private static final UUID COMPANY_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Instant SUBMITTED_AT = Instant.parse("2026-07-15T08:00:00Z");

    @Test
    void storesTrimmedInternationalPhone() {
        assertThat(contactMessage("  +966 50 123 4567  ").getSenderPhone())
                .isEqualTo("+966 50 123 4567");
    }

    @Test
    void supportsArabicAndPersianDigits() {
        assertThat(contactMessage("+٩٦٦ ٥٠ ١٢٣ ٤٥٦٧").getSenderPhone())
                .isEqualTo("+٩٦٦ ٥٠ ١٢٣ ٤٥٦٧");
        assertThat(contactMessage("+۹۶۶ ۵۰ ۱۲۳ ۴۵۶۷").getSenderPhone())
                .isEqualTo("+۹۶۶ ۵۰ ۱۲۳ ۴۵۶۷");
    }

    @Test
    void permitsOmittedPhoneForDataMinimization() {
        assertThat(contactMessage(null).getSenderPhone()).isNull();
        assertThat(contactMessage("   ").getSenderPhone()).isNull();
    }

    @Test
    void rejectsInvalidCharactersAndPlusPlacement() {
        assertThatThrownBy(() -> contactMessage("+966-ABC-1234"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderPhone is invalid");
        assertThatThrownBy(() -> contactMessage("966+501234567"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderPhone is invalid");
        assertThatThrownBy(() -> contactMessage("++966501234567"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderPhone is invalid");
    }

    @Test
    void rejectsTooFewOrTooManyDigits() {
        assertThatThrownBy(() -> contactMessage("123456"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderPhone is invalid");
        assertThatThrownBy(() -> contactMessage("1234567890123456"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderPhone is invalid");
    }

    private static ContactMessage contactMessage(String senderPhone) {
        return new ContactMessage(COMPANY_ID, "Ahmed", "sender@example.com", senderPhone,
                null, "Please contact me", SUBMITTED_AT);
    }
}
