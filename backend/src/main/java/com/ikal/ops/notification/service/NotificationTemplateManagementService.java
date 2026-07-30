package com.ikal.ops.notification.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.TemplateStatus;
import com.ikal.ops.notification.dto.NotificationTemplateManagementDtos.Response;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface NotificationTemplateManagementService {
    PageResponse<Response> list(PaginationRequest pagination, CurrentUser user);

    NotificationTemplate create(String code, String titleEn, String titleAr, String bodyEn,
            String bodyAr, NotificationChannel channel, CurrentUser user);

    NotificationTemplate update(UUID id, String titleEn, String titleAr, String bodyEn,
            String bodyAr, NotificationChannel channel, TemplateStatus status, CurrentUser user);
}
