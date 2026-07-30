package com.ikal.ops.notification.service;

import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;

public interface NotificationTemplateLookupService {
    NotificationTemplate getActive(String code, NotificationChannel channel);
}
