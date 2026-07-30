package com.ikal.ops.notification.integration;

/**
 * Integration-ready WhatsApp delivery port.
 *
 * <p>No Meta or third-party provider adapter is enabled for MVP. Adapters own provider template
 * mapping and secret-manager credential resolution.
 */
@FunctionalInterface
public interface WhatsAppNotificationGateway {
    void deliver(WhatsAppNotificationRequest request);
}
