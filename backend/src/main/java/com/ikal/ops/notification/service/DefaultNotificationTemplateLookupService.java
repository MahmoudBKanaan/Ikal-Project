package com.ikal.ops.notification.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.TemplateStatus;
import com.ikal.ops.notification.repository.NotificationTemplateRepository;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Resolves active, non-deleted templates by stable code and exact delivery channel. */
@Service
public class DefaultNotificationTemplateLookupService
        implements NotificationTemplateLookupService {
    private final NotificationTemplateRepository templateRepository;

    public DefaultNotificationTemplateLookupService(
            NotificationTemplateRepository templateRepository) {
        this.templateRepository = Objects.requireNonNull(
                templateRepository, "templateRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationTemplate getActive(String code, NotificationChannel channel) {
        String normalizedCode = normalizeCode(code);
        NotificationChannel requiredChannel = Objects.requireNonNull(
                channel, "channel is required");
        return templateRepository.findByCodeAndChannelAndStatusAndDeletedAtIsNull(
                        normalizedCode, requiredChannel, TemplateStatus.ACTIVE)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource(
                        "notification template"));
    }

    private static String normalizeCode(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("code is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z][A-Z0-9_]{0,99}")) {
            throw new IllegalArgumentException("code is invalid");
        }
        return normalized;
    }
}
