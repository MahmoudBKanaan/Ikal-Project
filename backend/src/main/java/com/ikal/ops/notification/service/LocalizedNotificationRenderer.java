package com.ikal.ops.notification.service;

import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.dto.LocalizedNotificationContent;
import java.util.Map;

public interface LocalizedNotificationRenderer {
    LocalizedNotificationContent render(
            NotificationTemplate template, String locale, Map<String, String> variables);

    default LocalizedNotificationContent preview(
            NotificationTemplate template, String locale, Map<String, String> variables) {
        return render(template, locale, variables);
    }
}
