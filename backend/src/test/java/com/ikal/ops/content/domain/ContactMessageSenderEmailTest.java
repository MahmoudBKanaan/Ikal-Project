package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ContactMessageSenderEmailTest {

    private static final UUID COMPANY_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Instant SUBMITTED_AT = Instant.parse("2026-07-15T08:00:00Z");

    @Test
    void storesNormalizedEmailWhenProvided() {
        assertThat(contactMessage("  SENDER@Example.COM  ").getSenderEmail())
                .isEqualTo("sender@example.com");
    }

    @Test
    void permitsOmittedEmail() {
        assertThat(contactMessage(null).getSenderEmail()).isNull();
        assertThat(contactMessage("   ").getSenderEmail()).isNull();
    }

    @Test
    void rejectsMalformedEmailWhenProvided() {
        assertThatThrownBy(() -> contactMessage("not-an-email"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderEmail is invalid");
        assertThatThrownBy(() -> contactMessage("sender@example"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderEmail is invalid");
    }

    @Test
    void rejectsUnsafeOrOversizedEmailWhenProvided() {
        assertThatThrownBy(() -> contactMessage("<script>@example.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderEmail is invalid");
        assertThatThrownBy(() -> contactMessage("a".repeat(245) + "@example.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("senderEmail is invalid");
    }

    private static ContactMessage contactMessage(String senderEmail) {
        return new ContactMessage(COMPANY_ID, "Ahmed", senderEmail, "+966501234567",
                null, "Please contact me", SUBMITTED_AT);
    }
}
