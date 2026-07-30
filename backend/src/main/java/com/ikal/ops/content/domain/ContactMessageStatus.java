package com.ikal.ops.content.domain;

/** Internal processing state for a message submitted through a public contact form. */
public enum ContactMessageStatus {
    NEW,
    IN_REVIEW,
    RESOLVED,
    SPAM
}
