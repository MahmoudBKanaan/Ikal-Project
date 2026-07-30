package com.ikal.ops.notification.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.TemplateStatus;
import com.ikal.ops.notification.dto.NotificationTemplateManagementDtos.Response;
import com.ikal.ops.notification.repository.NotificationTemplateRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultNotificationTemplateManagementService
        implements NotificationTemplateManagementService {
    private final NotificationTemplateRepository templates;

    public DefaultNotificationTemplateManagementService(NotificationTemplateRepository templates) {
        this.templates = Objects.requireNonNull(templates, "templates is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<Response> list(PaginationRequest pagination, CurrentUser user) {
        Objects.requireNonNull(pagination, "pagination is required");
        Objects.requireNonNull(user, "user is required");
        return PageResponse.from(
                templates.findAllByDeletedAtIsNullOrderByCodeAsc(pagination.toPageable()),
                Response::from);
    }

    @Override
    @Transactional
    public NotificationTemplate create(String code, String titleEn, String titleAr, String bodyEn,
            String bodyAr, NotificationChannel channel, CurrentUser user) {
        CurrentUser actor = Objects.requireNonNull(user, "user is required");
        String normalizedCode = Objects.requireNonNull(code, "code is required")
                .trim().toUpperCase(Locale.ROOT);
        if (templates.existsByCodeAndDeletedAtIsNull(normalizedCode)) {
            throw BusinessRuleException.duplicateCode();
        }
        NotificationTemplate template = new NotificationTemplate(
                normalizedCode, titleEn, titleAr, bodyEn, bodyAr, channel);
        template.markCreated(actor.userId());
        return templates.save(template);
    }

    @Override
    @Transactional
    public NotificationTemplate update(UUID id, String titleEn, String titleAr, String bodyEn,
            String bodyAr, NotificationChannel channel, TemplateStatus status, CurrentUser user) {
        CurrentUser actor = Objects.requireNonNull(user, "user is required");
        NotificationTemplate template = templates.findById(Objects.requireNonNull(id, "id is required"))
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource(
                        "notification_template"));
        template.updateContent(titleEn, titleAr, bodyEn, bodyAr);
        template.changeChannel(channel);
        if (Objects.requireNonNull(status, "status is required") == TemplateStatus.ACTIVE) {
            template.activate();
        } else {
            template.deactivate();
        }
        template.markUpdated(actor.userId());
        return templates.save(template);
    }
}
