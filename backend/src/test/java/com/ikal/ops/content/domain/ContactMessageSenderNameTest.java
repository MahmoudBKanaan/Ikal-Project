package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ContactMessageSenderNameTest {

    private static final UUID COMPANY_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Instant SUBMITTED_AT = Instant.parse("2026-07-15T08:00:00Z");

    @Test
    void storesTrimmedSenderName() {
        ContactMessage message = contactMessage("  Ahmed Alqahtani  ");

        assertThat(message.getSenderName()).isEqualTo("Ahmed Alqahtani");
    }

    @Test
    void supportsArabicSenderName() {
        ContactMessage message = contactMessage("  أحمد القحطاني  ");

        assertThat(message.getSenderName()).isEqualTo("أحمد القحطاني");
    }

    @Test
    void rejectsBlankSenderName() {
        assertThatThrownBy(() -> contactMessage("   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderName is required");
    }

    @Test
    void rejectsSenderNameLongerThan255CodePoints() {
        assertThatThrownBy(() -> contactMessage("a".repeat(256)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderName is invalid");
    }

    @Test
    void rejectsUnsafeSenderName() {
        assertThatThrownBy(() -> contactMessage("<script>alert(1)</script>"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderName is invalid");
        assertThatThrownBy(() -> contactMessage("Ahmed\u0000"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderName is invalid");
    }

    private static ContactMessage contactMessage(String senderName) {
        return new ContactMessage(COMPANY_ID, senderName, "sender@example.com", null,
                null, "Please contact me", SUBMITTED_AT);
    }
}
