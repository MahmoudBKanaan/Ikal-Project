package com.ikal.ops.recruitment.domain;

/** Recruitment application lifecycle states defined by SKB section 24.2. */
public enum JobApplicationStatus {
    SUBMITTED,
    UNDER_REVIEW,
    SHORTLISTED,
    INTERVIEW,
    ACCEPTED,
    REJECTED,
    WITHDRAWN
}
