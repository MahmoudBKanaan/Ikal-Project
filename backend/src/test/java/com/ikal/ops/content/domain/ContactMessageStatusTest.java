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

        message.resolve();
        assertThat(message.getStatus()).isEqualTo(ContactMessageStatus.RESOLVED);
    }

    @Test
    void supportsDirectResolutionAndSpamClassification() {
        ContactMessage resolved = contactMessage();
        resolved.resolve();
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
        resolved.resolve();
        assertThatThrownBy(resolved::markInReview)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("RESOLVED");

        ContactMessage spam = contactMessage();
        spam.markSpam();
        assertThatThrownBy(spam::resolve)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SPAM");
    }

    private static ContactMessage contactMessage() {
        return new ContactMessage(
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                "Ahmed", null, "+966501234567", null, "Please contact me",
                "/contact", null, Instant.parse("2026-07-15T08:00:00Z"));
    }
}
