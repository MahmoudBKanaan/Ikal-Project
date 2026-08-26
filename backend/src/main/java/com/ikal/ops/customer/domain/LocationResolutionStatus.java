package com.ikal.ops.customer.domain;

/** Result of matching a customer address to the National Address catalogue. */
public enum LocationResolutionStatus {
    RESOLVED,
    UNRESOLVED,
    AMBIGUOUS
}
