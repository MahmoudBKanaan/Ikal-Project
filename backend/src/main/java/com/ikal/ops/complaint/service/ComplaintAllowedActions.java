package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintManagementAction;
import java.util.ArrayList;
import java.util.List;

/** One authoritative mapping from complaint state to management actions. */
public final class ComplaintAllowedActions {
    private ComplaintAllowedActions() {
    }

    public static List<ComplaintManagementAction> forComplaint(Complaint complaint) {
        List<ComplaintManagementAction> actions = new ArrayList<>();
        switch (complaint.getStatus()) {
            case OPEN -> {
                addAssignmentActions(actions, complaint);
                actions.add(ComplaintManagementAction.REPLY);
                actions.add(ComplaintManagementAction.REJECT);
                actions.add(ComplaintManagementAction.CLOSE);
            }
            case IN_REVIEW, WAITING_CUSTOMER -> {
                addAssignmentActions(actions, complaint);
                actions.add(ComplaintManagementAction.REPLY);
                actions.add(ComplaintManagementAction.RESOLVE);
                actions.add(ComplaintManagementAction.REJECT);
                actions.add(ComplaintManagementAction.CLOSE);
            }
            case RESOLVED, REJECTED -> {
                actions.add(ComplaintManagementAction.CLOSE);
                actions.add(ComplaintManagementAction.REOPEN);
            }
            case CLOSED -> {
            }
        }
        return List.copyOf(actions);
    }

    private static void addAssignmentActions(
            List<ComplaintManagementAction> actions, Complaint complaint) {
        actions.add(ComplaintManagementAction.ASSIGN);
        if (complaint.getAssignedTo() != null) {
            actions.add(ComplaintManagementAction.UNASSIGN);
        }
    }
}
