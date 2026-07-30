package com.ikal.ops.content.service;

import com.ikal.ops.content.domain.ContactMessageStatus;
import com.ikal.ops.content.dto.ManagementContactMessageSummary;
import com.ikal.ops.content.repository.ContactMessageRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Tenant-scoped, explicitly authorized contact-message triage search. */
@Service
public class ManagementContactMessageSearchService {
    public static final String READ_PERMISSION = "content.contact_message.read";

    private final ContactMessageRepository messages;
    private final PermissionService permissions;

    public ManagementContactMessageSearchService(
            ContactMessageRepository messages, PermissionService permissions) {
        this.messages = Objects.requireNonNull(messages, "messages is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
    }

    @Transactional(readOnly = true)
    public List<ManagementContactMessageSummary> search(
            ContactMessageStatus status, String query, CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        permissions.require(user, READ_PERMISSION, RequiredScope.ikalCompany(user.ikalCompanyId()));
        String normalizedQuery = normalizeQuery(query);
        return messages.searchManagement(user.ikalCompanyId(), status, normalizedQuery).stream()
                .map(message -> new ManagementContactMessageSummary(
                        message.getId(), message.getSenderName(), message.getSenderPhone(),
                        message.getSenderEmail(), message.getSubject(), message.getMessageBody(),
                        message.getSourcePage(), message.getSourceApp(), message.getStatus(),
                        message.getSubmittedAt(), message.getCreatedAt()))
                .toList();
    }

    private static String normalizeQuery(String query) {
        if (!StringUtils.hasText(query)) {
            return null;
        }
        String normalized = query.trim();
        if (normalized.codePointCount(0, normalized.length()) > 255
                || normalized.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("query is invalid");
        }
        return normalized;
    }
}
