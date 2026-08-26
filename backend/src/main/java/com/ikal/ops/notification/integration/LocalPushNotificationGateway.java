package com.ikal.ops.notification.integration;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Deterministic local provider used by automated tests and the local developer profile. */
@Component
@ConditionalOnProperty(name = "ikal.notifications.push.provider", havingValue = "local",
        matchIfMissing = true)
public class LocalPushNotificationGateway implements PushNotificationGateway {
    private final CopyOnWriteArrayList<PushNotificationRequest> delivered =
            new CopyOnWriteArrayList<>();

    @Override
    public void deliver(PushNotificationRequest request) {
        delivered.add(request);
    }

    public List<PushNotificationRequest> delivered() {
        return List.copyOf(delivered);
    }

    public void clear() {
        delivered.clear();
    }
}
