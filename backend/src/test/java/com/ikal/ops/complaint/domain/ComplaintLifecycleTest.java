package com.ikal.ops.complaint.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ComplaintLifecycleTest {
    private static final Instant BASE = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void supportsReviewCustomerWaitResolutionReopenRejectionAndFinalClosure() {
        Complaint complaint = complaint();

        complaint.transitionTo(ComplaintStatus.IN_REVIEW, BASE.plusSeconds(1));
        assertOpenLifecycle(complaint, ComplaintStatus.IN_REVIEW);
        complaint.transitionTo(ComplaintStatus.WAITING_CUSTOMER, BASE.plusSeconds(2));
        assertOpenLifecycle(complaint, ComplaintStatus.WAITING_CUSTOMER);
        complaint.transitionTo(ComplaintStatus.RESOLVED, BASE.plusSeconds(3));
        assertOpenLifecycle(complaint, ComplaintStatus.RESOLVED);
        complaint.transitionTo(ComplaintStatus.IN_REVIEW, BASE.plusSeconds(4));
        assertOpenLifecycle(complaint, ComplaintStatus.IN_REVIEW);
        complaint.transitionTo(ComplaintStatus.REJECTED, BASE.plusSeconds(5));
        assertOpenLifecycle(complaint, ComplaintStatus.REJECTED);

        Instant closedAt = BASE.plusSeconds(6);
        complaint.transitionTo(ComplaintStatus.CLOSED, closedAt);
        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.CLOSED);
        assertThat(complaint.getClosedAt()).isEqualTo(closedAt);
    }

    @Test
    void everyForbiddenTransitionIsRejectedWithoutPartialMutation() {
        assertForbidden(ComplaintStatus.OPEN, ComplaintStatus.RESOLVED);
        assertForbidden(ComplaintStatus.RESOLVED, ComplaintStatus.OPEN);
        assertForbidden(ComplaintStatus.RESOLVED, ComplaintStatus.WAITING_CUSTOMER);
        assertForbidden(ComplaintStatus.REJECTED, ComplaintStatus.OPEN);
        assertForbidden(ComplaintStatus.REJECTED, ComplaintStatus.WAITING_CUSTOMER);
        for (ComplaintStatus target : ComplaintStatus.values()) {
            if (target != ComplaintStatus.CLOSED) {
                assertForbidden(ComplaintStatus.CLOSED, target);
            }
        }
    }

    @Test
    void finalClosureMakesDetailsAndAssignmentImmutable() {
        Complaint complaint = complaint();
        UUID assignee = UUID.randomUUID();
        complaint.assignTo(assignee);
        complaint.transitionTo(ComplaintStatus.IN_REVIEW, BASE.plusSeconds(1));
        complaint.transitionTo(ComplaintStatus.RESOLVED, BASE.plusSeconds(2));
        complaint.transitionTo(ComplaintStatus.CLOSED, BASE.plusSeconds(3));

        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.DELIVERY, "Changed", "Changed details"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("closed complaint cannot be updated");
        assertThatThrownBy(() -> complaint.assignTo(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(complaint::unassign).isInstanceOf(IllegalStateException.class);
        assertThat(complaint.getCategory()).isEqualTo(ComplaintCategory.OTHER);
        assertThat(complaint.getSubject()).isEqualTo("Subject");
        assertThat(complaint.getAssignedTo()).isEqualTo(assignee);
        assertThat(complaint.getClosedAt()).isEqualTo(BASE.plusSeconds(3));
    }

    @Test
    void repeatedSameStateCommandsDoNotInventClosureTimestamps() {
        Complaint complaint = complaint();
        complaint.transitionTo(ComplaintStatus.IN_REVIEW, BASE.plusSeconds(1));
        complaint.transitionTo(ComplaintStatus.IN_REVIEW, BASE.plusSeconds(2));
        assertOpenLifecycle(complaint, ComplaintStatus.IN_REVIEW);

        complaint.transitionTo(ComplaintStatus.CLOSED, BASE.plusSeconds(3));
        complaint.transitionTo(ComplaintStatus.CLOSED, BASE.plusSeconds(4));
        assertThat(complaint.getClosedAt()).isEqualTo(BASE.plusSeconds(3));
    }

    private static void assertForbidden(ComplaintStatus current, ComplaintStatus target) {
        Complaint complaint = complaintIn(current);
        Instant originalClosedAt = complaint.getClosedAt();

        assertThatThrownBy(() -> complaint.transitionTo(target, BASE.plusSeconds(100)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(complaint.getStatus()).isEqualTo(current);
        assertThat(complaint.getClosedAt()).isEqualTo(originalClosedAt);
    }

    private static Complaint complaintIn(ComplaintStatus status) {
        Complaint complaint = complaint();
        if (status == ComplaintStatus.OPEN) return complaint;
        if (status == ComplaintStatus.IN_REVIEW) {
            complaint.transitionTo(status, BASE.plusSeconds(1));
        } else if (status == ComplaintStatus.WAITING_CUSTOMER) {
            complaint.transitionTo(status, BASE.plusSeconds(1));
        } else if (status == ComplaintStatus.RESOLVED) {
            complaint.transitionTo(ComplaintStatus.IN_REVIEW, BASE.plusSeconds(1));
            complaint.transitionTo(status, BASE.plusSeconds(2));
        } else if (status == ComplaintStatus.REJECTED) {
            complaint.transitionTo(status, BASE.plusSeconds(1));
        } else {
            complaint.transitionTo(status, BASE.plusSeconds(1));
        }
        return complaint;
    }

    private static void assertOpenLifecycle(Complaint complaint, ComplaintStatus status) {
        assertThat(complaint.getStatus()).isEqualTo(status);
        assertThat(complaint.getClosedAt()).isNull();
    }

    private static Complaint complaint() {
        return new Complaint(UUID.randomUUID(), null, UUID.randomUUID(),
                ComplaintCategory.OTHER, "Subject", "Description");
    }
}
