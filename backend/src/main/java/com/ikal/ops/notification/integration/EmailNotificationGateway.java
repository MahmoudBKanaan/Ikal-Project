package com.ikal.ops.notification.integration;

/**
 * Integration-ready email delivery port.
 *
 * <p>No provider adapter is enabled for MVP; a future adapter must obtain credentials from the
 * approved secret manager rather than this contract or persisted notification data.
 */
@FunctionalInterface
public interface EmailNotificationGateway {
    void deliver(EmailNotificationRequest request);
}
