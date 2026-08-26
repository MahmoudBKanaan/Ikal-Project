package com.ikal.ops.complaint.domain;

/** Named management transitions the server currently allows for a complaint. */
public enum ComplaintManagementAction {
    ASSIGN,
    UNASSIGN,
    REPLY,
    RESOLVE,
    REJECT,
    CLOSE,
    REOPEN
}
