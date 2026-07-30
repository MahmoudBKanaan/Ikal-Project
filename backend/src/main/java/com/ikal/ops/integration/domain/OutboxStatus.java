package com.ikal.ops.integration.domain;

public enum OutboxStatus {
    PENDING,
    PROCESSING,
    FAILED,
    PUBLISHED,
    DEAD_LETTER
}
