package com.ikal.ops.integration.domain;

/** Generic integration capability classification; individual provider identities remain data. */
public enum IntegrationProviderType {
    ORDER_PLATFORM,
    PAYMENT_GATEWAY,
    MESSAGING,
    IDENTITY,
    FILE_STORAGE,
    OTHER
}
