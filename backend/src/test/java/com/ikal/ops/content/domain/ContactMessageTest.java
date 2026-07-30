package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ContactMessageTest {

    @Test
    void createsTenantScopedNewMessageAndNormalizesInput() {
        UUID companyId = UUID.randomUUID();
        Instant submittedAt = Instant.parse("2026-07-15T08:00:00Z");

        ContactMessage contactMessage = new ContactMessage(companyId, "  Ahmed  ",
                " AHMED@EXAMPLE.COM ", null, "  General question  ",
                "  أحتاج إلى المساعدة  ", submittedAt);

        assertThat(contactMessage.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(contactMessage.getSenderName()).isEqualTo("Ahmed");
        assertThat(contactMessage.getSenderEmail()).isEqualTo("ahmed@example.com");
        assertThat(contactMessage.getSenderPhone()).isNull();
        assertThat(contactMessage.getSubject()).isEqualTo("  General question  ");
        assertThat(contactMessage.getMessage()).isEqualTo("  أحتاج إلى المساعدة  ");
        assertThat(contactMessage.getStatus()).isEqualTo(ContactMessageStatus.NEW);
        assertThat(contactMessage.getSubmittedAt()).isEqualTo(submittedAt);
    }

    @Test
    void rejectsMissingRequiredFields() {
        UUID companyId = UUID.randomUUID();
        Instant now = Instant.now();

        assertThatThrownBy(() -> new ContactMessage(companyId, " ", "a@example.com",
                null, null, "Hello", now)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ContactMessage(companyId, "Ahmed", "invalid",
                null, null, "Hello", now)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ContactMessage(companyId, "Ahmed", "a@example.com",
                null, null, " ", now)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ContactMessage(companyId, "Ahmed", "a@example.com",
                null, null, "Hello", null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void rejectsDangerousHtmlAndControlCharacters() {
        UUID companyId = UUID.randomUUID();
        Instant now = Instant.now();

        assertThatThrownBy(() -> new ContactMessage(companyId, "Ahmed", "a@example.com",
                null, null, "<script>alert(1)</script>", now))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ContactMessage(companyId, "Ahmed\u0000", "a@example.com",
                null, null, "Hello", now)).isInstanceOf(IllegalArgumentException.class);
    }
}
