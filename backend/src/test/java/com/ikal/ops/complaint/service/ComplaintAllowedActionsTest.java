package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintManagementAction;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ComplaintAllowedActionsTest {
    @Test
    void openUnassignedComplaintAllowsAssignReplyRejectClose() {
        Complaint complaint = complaint();
        assertThat(ComplaintAllowedActions.forComplaint(complaint)).containsExactly(
                ComplaintManagementAction.ASSIGN,
                ComplaintManagementAction.REPLY,
                ComplaintManagementAction.REJECT,
                ComplaintManagementAction.CLOSE);
    }

    @Test
    void assignedInReviewComplaintAllowsUnassignAndResolve() {
        Complaint complaint = complaint();
        complaint.assignTo(UUID.randomUUID());
        complaint.transitionTo(ComplaintStatus.IN_REVIEW, Instant.parse("2026-07-14T12:00:00Z"));
        assertThat(ComplaintAllowedActions.forComplaint(complaint)).contains(
                ComplaintManagementAction.ASSIGN,
                ComplaintManagementAction.UNASSIGN,
                ComplaintManagementAction.REPLY,
                ComplaintManagementAction.RESOLVE,
                ComplaintManagementAction.REJECT,
                ComplaintManagementAction.CLOSE);
    }

    @Test
    void resolvedComplaintAllowsApprovedReopenAndCloseOnly() {
        Complaint complaint = complaint();
        Instant now = Instant.parse("2026-07-14T12:00:00Z");
        complaint.transitionTo(ComplaintStatus.IN_REVIEW, now);
        complaint.transitionTo(ComplaintStatus.RESOLVED, now);
        assertThat(ComplaintAllowedActions.forComplaint(complaint)).containsExactly(
                ComplaintManagementAction.CLOSE, ComplaintManagementAction.REOPEN);
    }

    @Test
    void closedComplaintHasNoActions() {
        Complaint complaint = complaint();
        Instant now = Instant.parse("2026-07-14T12:00:00Z");
        complaint.transitionTo(ComplaintStatus.CLOSED, now);
        assertThat(ComplaintAllowedActions.forComplaint(complaint)).isEmpty();
    }

    private static Complaint complaint() {
        return new Complaint(
                UUID.randomUUID(), null, UUID.randomUUID(), ComplaintCategory.SERVICE,
                "Subject", "Description");
    }
}
