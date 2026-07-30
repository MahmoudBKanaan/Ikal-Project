package com.ikal.ops.notification.integration;

/**
 * Integration-ready SMS delivery port.
 *
 * <p>No telecom provider adapter is enabled for MVP. Future adapters must resolve credentials
 * through the approved secret manager and must not persist them in notification records.
 */
@FunctionalInterface
public interface SmsNotificationGateway {
    void deliver(SmsNotificationRequest request);
}
