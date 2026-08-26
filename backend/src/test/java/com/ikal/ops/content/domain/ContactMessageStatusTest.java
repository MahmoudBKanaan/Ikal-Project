package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ContactMessageStatusTest {

    @Test
    void newSubmissionStartsWithNewStatus() {
        assertThat(contactMessage().getStatus()).isEqualTo(ContactMessageStatus.NEW);
    }

    @Test
    void supportsReviewAndResolutionWorkflow() {
        ContactMessage message = contactMessage();

        message.markInReview();
        assertThat(message.getStatus()).isEqualTo(ContactMessageStatus.IN_REVIEW);

        resolve(message);
        assertThat(message.getStatus()).isEqualTo(ContactMessageStatus.RESOLVED);
    }

    @Test
    void supportsDirectResolutionAndSpamClassification() {
        ContactMessage resolved = contactMessage();
        resolve(resolved);
        assertThat(resolved.getStatus()).isEqualTo(ContactMessageStatus.RESOLVED);

        ContactMessage spam = contactMessage();
        spam.markSpam();
        assertThat(spam.getStatus()).isEqualTo(ContactMessageStatus.SPAM);
    }

    @Test
    void repeatingCurrentTransitionIsIdempotent() {
        ContactMessage message = contactMessage();
        message.markInReview();

        message.markInReview();

        assertThat(message.getStatus()).isEqualTo(ContactMessageStatus.IN_REVIEW);
    }

    @Test
    void terminalStatusesCannotBeReopenedOrReclassified() {
        ContactMessage resolved = contactMessage();
        resolve(resolved);
        assertThatThrownBy(resolved::markInReview)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("RESOLVED");

        ContactMessage spam = contactMessage();
        spam.markSpam();
        assertThatThrownBy(() -> resolve(spam))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SPAM");
    }

    private static ContactMessage contactMessage() {
        return new ContactMessage(
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                "Ahmed", null, "+966501234567", null, "Please contact me",
                "/contact", null, Instant.parse("2026-07-15T08:00:00Z"));
    }

    private static void resolve(ContactMessage message) {
        message.resolve(UUID.fromString("00000000-0000-0000-0000-000000000002"),
                Instant.parse("2026-07-15T09:00:00Z"), "Handled by support");
    }
}
