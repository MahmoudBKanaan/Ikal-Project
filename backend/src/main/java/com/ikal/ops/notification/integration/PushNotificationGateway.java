package com.ikal.ops.notification.integration;

/**
 * Integration-ready push delivery port.
 *
 * <p>No FCM or APNs adapter is enabled for MVP. Future adapters own device registration and
 * secret-manager credential resolution.
 */
@FunctionalInterface
public interface PushNotificationGateway {
    void deliver(PushNotificationRequest request);
}
