package com.ikal.ops.complaint.domain;

/** Queue priority derived from the current workflow status. Not a separately assigned SLA. */
public enum ComplaintPriority {
    HIGH,
    MEDIUM,
    NORMAL,
    LOW;

    public static ComplaintPriority fromStatus(ComplaintStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("status is required");
        }
        return switch (status) {
            case OPEN -> HIGH;
            case IN_REVIEW -> MEDIUM;
            case WAITING_CUSTOMER -> NORMAL;
            case RESOLVED, REJECTED, CLOSED -> LOW;
        };
    }
}
