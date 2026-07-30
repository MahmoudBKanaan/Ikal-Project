package com.ikal.ops.complaint.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ComplaintReplyTest {
    @Test
    void recordsImmutableArabicCustomerVisibleReply() throws Exception {
        UUID complaintId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-07-14T12:00:00Z");
        ComplaintReply reply = new ComplaintReply(
                complaintId, authorId, " تم استلام ملاحظتك وجارٍ المتابعة ", true, createdAt);

        assertThat(reply.getComplaintId()).isEqualTo(complaintId);
        assertThat(reply.getAuthorUserId()).isEqualTo(authorId);
        assertThat(reply.getBody()).isEqualTo(" تم استلام ملاحظتك وجارٍ المتابعة ");
        assertThat(reply.isCustomerVisible()).isTrue();
        assertThat(reply.getCreatedAt()).isEqualTo(createdAt);
        assertThat(ComplaintReply.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(ComplaintReply.class.getAnnotation(Table.class).name())
                .isEqualTo("complaint_replies");
        for (String field : java.util.List.of(
                "complaintId", "authorUserId", "body", "customerVisible", "createdAt")) {
            assertThat(ComplaintReply.class.getDeclaredField(field)
                    .getAnnotation(Column.class).updatable()).isFalse();
        }
    }

    @Test
    void rejectsMissingOversizedControlAndExecutableReplyBodies() {
        UUID complaintId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        Instant now = Instant.now();
        assertThatThrownBy(() -> new ComplaintReply(
                        complaintId, authorId, " ", true, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("body is required");
        assertThatThrownBy(() -> new ComplaintReply(
                        complaintId, authorId, "R".repeat(4001), true, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("body is invalid");
        assertThatThrownBy(() -> new ComplaintReply(
                        complaintId, authorId, "bad\nreply", true, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("body is invalid");
        assertThatThrownBy(() -> new ComplaintReply(
                        complaintId, authorId, "<script>x</script>", true, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("body is invalid");
    }
}
