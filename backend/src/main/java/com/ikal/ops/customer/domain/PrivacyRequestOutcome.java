package com.ikal.ops.customer.domain;

/** Approved management outcomes for a privacy-request resolve action. */
public enum PrivacyRequestOutcome {
    COMPLETED,
    REJECTED;

    public PrivacyRequestStatus resultingStatus() {
        return this == COMPLETED ? PrivacyRequestStatus.RESOLVED : PrivacyRequestStatus.REJECTED;
    }
}
