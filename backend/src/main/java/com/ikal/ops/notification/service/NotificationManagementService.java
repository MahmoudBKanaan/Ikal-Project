package com.ikal.ops.notification.service;

import static com.ikal.ops.notification.dto.NotificationManagementDtos.*;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.notification.domain.*;
import com.ikal.ops.notification.dto.LocalizedNotificationContent;
import com.ikal.ops.notification.dto.NotificationTemplateManagementDtos;
import com.ikal.ops.notification.repository.*;
import com.ikal.ops.security.*;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.repository.AppUserRepository;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class NotificationManagementService {
    private static final List<String> ACCESS = List.of(
            "notification.template.manage", "notification.send");
    private final NotificationTemplateManagementService templateCommands;
    private final NotificationTemplateRepository templates;
    private final NotificationRepository notifications;
    private final NotificationDispatchRepository dispatches;
    private final NotificationDeliveryAttemptRepository attempts;
    private final NotificationCommandReceiptRepository receipts;
    private final OutboxEventRepository outbox;
    private final InAppNotificationCreationService inboxNotifications;
    private final LocalizedNotificationRenderer renderer;
    private final AppUserRepository users;
    private final PermissionService permissions;
    private final AuditService audit;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public NotificationManagementService(
            NotificationTemplateManagementService templateCommands,
            NotificationTemplateRepository templates,
            NotificationRepository notifications,
            NotificationDispatchRepository dispatches,
            NotificationDeliveryAttemptRepository attempts,
            NotificationCommandReceiptRepository receipts,
            OutboxEventRepository outbox,
            InAppNotificationCreationService inboxNotifications,
            LocalizedNotificationRenderer renderer,
            AppUserRepository users,
            PermissionService permissions,
            AuditService audit,
            JdbcTemplate jdbc,
            Clock clock) {
        this.templateCommands = templateCommands;
        this.templates = templates;
        this.notifications = notifications;
        this.dispatches = dispatches;
        this.attempts = attempts;
        this.receipts = receipts;
        this.outbox = outbox;
        this.inboxNotifications = inboxNotifications;
        this.renderer = renderer;
        this.users = users;
        this.permissions = permissions;
        this.audit = audit;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationTemplateManagementDtos.Response> searchTemplates(
            PaginationRequest page, CurrentUser user) {
        authorizeTemplate(user);
        return templateCommands.list(page, user);
    }

    @Transactional(readOnly = true)
    public NotificationTemplateManagementDtos.Response getTemplate(UUID id, CurrentUser user) {
        authorizeTemplate(user);
        return NotificationTemplateManagementDtos.Response.from(template(id));
    }

    @Transactional
    public NotificationTemplateManagementDtos.Response createTemplate(
            NotificationTemplateManagementDtos.CreateRequest request, String key, CurrentUser user) {
        authorizeTemplate(user);
        String fingerprint = fingerprint("template-create", request);
        UUID replay = replay(user, key, "template-create", fingerprint);
        if (replay != null) return NotificationTemplateManagementDtos.Response.from(template(replay));
        NotificationTemplate value = templateCommands.create(request.code(), request.titleEn(),
                request.titleAr(), request.bodyEn(), request.bodyAr(), request.channel(), user);
        saveReceipt(user, key, "template-create", fingerprint, value.getId());
        record(user, "notification.template.created", "NOTIFICATION_TEMPLATE", value.getId());
        return NotificationTemplateManagementDtos.Response.from(value);
    }

    @Transactional
    public NotificationTemplateManagementDtos.Response updateTemplate(UUID id,
            NotificationTemplateManagementDtos.UpdateRequest request, String key, CurrentUser user) {
        authorizeTemplate(user);
        String fingerprint = fingerprint("template-update:" + id, request);
        UUID replay = replay(user, key, "template-update", fingerprint);
        if (replay != null) return NotificationTemplateManagementDtos.Response.from(template(replay));
        NotificationTemplate value = templateCommands.update(id, request.titleEn(), request.titleAr(),
                request.bodyEn(), request.bodyAr(), request.channel(), request.status(), user);
        saveReceipt(user, key, "template-update", fingerprint, value.getId());
        record(user, "notification.template.updated", "NOTIFICATION_TEMPLATE", value.getId());
        return NotificationTemplateManagementDtos.Response.from(value);
    }

    @Transactional
    public PreviewResponse previewTemplate(UUID id, PreviewRequest request, String key, CurrentUser user) {
        authorizeTemplate(user);
        NotificationTemplate template = template(id);
        String fingerprint = fingerprint("template-preview:" + id, request);
        UUID replay = replay(user, key, "template-preview", fingerprint);
        LocalizedNotificationContent rendered = renderer.preview(
                template, request.locale(), safeVariables(request.variables()));
        if (replay == null) {
            saveReceipt(user, key, "template-preview", fingerprint, id);
            record(user, "notification.template.previewed", "NOTIFICATION_TEMPLATE", id);
        }
        return PreviewResponse.from(rendered);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public NotificationResponse send(SendRequest request, String key, CurrentUser user) {
        authorizeSend(user);
        String fingerprint = fingerprint("notification-send", request);
        UUID replay = replay(user, key, "notification-send", fingerprint);
        if (replay != null) return response(dispatch(replay, user));
        NotificationTemplate template = template(request.templateId());
        if (template.getStatus() != TemplateStatus.ACTIVE) {
            throw new IllegalStateException("only active notification templates can be sent");
        }
        AppUser recipient = users.findAccessibleById(request.recipientUserId(), user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("notification recipient"));
        Map<String, String> variables = safeVariables(request.variables());
        LocalizedNotificationContent english = renderer.render(template, "en", variables);
        LocalizedNotificationContent arabic = renderer.render(template, "ar", variables);
        Notification notification = inboxNotifications.create(
                new com.ikal.ops.notification.command.CreateInAppNotificationCommand(
                        recipient.getId(), request.type(), english.title(), arabic.title(),
                        english.message(), arabic.message()), user.userId());
        NotificationDispatch dispatch = new NotificationDispatch(user.ikalCompanyId(),
                notification.getId(), template.getId(), template.getChannel(), request.locale());
        dispatch.markCreated(user.userId());
        dispatches.save(dispatch);
        queueDelivery(dispatch, "Notification.DeliveryRequested");
        deliver(dispatch, notification, recipient, user);
        saveReceipt(user, key, "notification-send", fingerprint, dispatch.getId());
        record(user, "notification.sent", "NOTIFICATION", dispatch.getId());
        return response(dispatch);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> searchNotifications(
            PaginationRequest page, CurrentUser user) {
        authorizeHistory(user);
        Page<NotificationDispatch> result = dispatches
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        user.ikalCompanyId(), page.toPageable());
        Map<UUID, Notification> notificationsById = new HashMap<>();
        this.notifications.findAllById(result.stream()
                        .map(NotificationDispatch::getNotificationId).distinct().toList())
                .forEach(value -> notificationsById.put(value.getId(), value));
        Map<UUID, NotificationTemplate> templatesById = new HashMap<>();
        templates.findAllById(result.stream()
                        .map(NotificationDispatch::getTemplateId).distinct().toList())
                .forEach(value -> templatesById.put(value.getId(), value));
        return PageResponse.from(result, dispatch -> response(dispatch,
                required(notificationsById, dispatch.getNotificationId(), "notification"),
                required(templatesById, dispatch.getTemplateId(), "notification_template")));
    }

    @Transactional(readOnly = true)
    public PageResponse<DeliveryAttemptResponse> deliveries(
            UUID id, PaginationRequest page, CurrentUser user) {
        NotificationDispatch dispatch = dispatch(id, user);
        return PageResponse.from(attempts.findAllByDispatchIdOrderByAttemptNumberDesc(
                dispatch.getId(), page.toPageable()), DeliveryAttemptResponse::from);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public NotificationResponse retry(UUID id, String key, CurrentUser user) {
        authorizeSend(user);
        NotificationDispatch dispatch = dispatch(id, user);
        String fingerprint = fingerprint("notification-retry:" + id, id);
        UUID replay = replay(user, key, "notification-retry", fingerprint);
        if (replay != null) return response(dispatch(replay, user));
        if (dispatch.getStatus() != NotificationDispatchStatus.FAILED) {
            throw new IllegalStateException("only failed notification delivery can be retried");
        }
        Notification notification = notification(dispatch.getNotificationId());
        AppUser recipient = users.findAccessibleById(
                        notification.getRecipientUserId(), user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("notification recipient"));
        queueDelivery(dispatch, "Notification.DeliveryRetryRequested");
        deliver(dispatch, notification, recipient, user);
        saveReceipt(user, key, "notification-retry", fingerprint, dispatch.getId());
        record(user, "notification.delivery.retried", "NOTIFICATION", dispatch.getId());
        return response(dispatch);
    }

    /** Controlled local/dev delivery hook. Authorization is enforced by the profile-gated caller. */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public NotificationResponse devDeliver(UUID id, CurrentUser actor) {
        NotificationDispatch dispatch = devDispatch(id, actor);
        Notification notification = notification(dispatch.getNotificationId());
        AppUser recipient = users.findAccessibleById(notification.getRecipientUserId(), actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("notification recipient"));
        deliver(dispatch, notification, recipient, actor);
        return response(dispatch);
    }

    /** Controlled local/dev failure hook that still appends a real delivery attempt. */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public NotificationResponse devFail(UUID id, String reason, CurrentUser actor) {
        NotificationDispatch dispatch = devDispatch(id, actor);
        Instant now = clock.instant();
        attempts.save(NotificationDeliveryAttempt.failed(actor.ikalCompanyId(), dispatch.getId(),
                dispatch.getAttemptCount() + 1, dispatch.getChannel(), null, reason,
                actor.userId(), now));
        dispatch.recordFailure(reason);
        dispatch.markUpdated(actor.userId());
        dispatches.save(dispatch);
        return response(dispatch);
    }

    private NotificationDispatch devDispatch(UUID id, CurrentUser actor) {
        return dispatches.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("notification"));
    }

    private void deliver(NotificationDispatch dispatch, Notification notification,
            AppUser recipient, CurrentUser actor) {
        Instant now = clock.instant();
        String destination = destination(dispatch.getChannel(), recipient);
        String masked = mask(dispatch.getChannel(), destination);
        int number = dispatch.getAttemptCount() + 1;
        if (destination == null) {
            String error = "recipient has no destination for " + dispatch.getChannel();
            attempts.save(NotificationDeliveryAttempt.failed(actor.ikalCompanyId(), dispatch.getId(),
                    number, dispatch.getChannel(), null, error, actor.userId(), now));
            dispatch.recordFailure(error);
            dispatch.markUpdated(actor.userId());
            dispatches.save(dispatch);
            return;
        }
        String externalId = "local-" + UUID.randomUUID();
        NotificationDeliveryAttempt attempt = attempts.saveAndFlush(NotificationDeliveryAttempt.sent(
                actor.ikalCompanyId(), dispatch.getId(), number, dispatch.getChannel(), masked,
                externalId, actor.userId(), now));
        LocalizedNotificationContent content = localized(notification, dispatch.getLocale());
        jdbc.update("""
                INSERT INTO notification_local_inbox
                    (ikal_company_id, delivery_attempt_id, notification_id, channel, locale,
                     destination, title, body, received_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, actor.ikalCompanyId(), attempt.getId(), notification.getId(),
                dispatch.getChannel().name(), dispatch.getLocale(), destination,
                content.title(), content.message(), java.sql.Timestamp.from(now));
        dispatch.recordSent(now);
        dispatch.markUpdated(actor.userId());
        dispatches.save(dispatch);
    }

    private void queueDelivery(NotificationDispatch dispatch, String eventType) {
        String payload = "{\"dispatchId\":\"" + dispatch.getId()
                + "\",\"notificationId\":\"" + dispatch.getNotificationId()
                + "\",\"channel\":\"" + dispatch.getChannel().name() + "\"}";
        outbox.save(new OutboxEvent("Notification", dispatch.getId(), eventType, payload));
    }

    private String destination(NotificationChannel channel, AppUser recipient) {
        return switch (channel) {
            case IN_APP -> "app-user:" + recipient.getId();
            case EMAIL -> blankToNull(recipient.getEmail());
            case SMS, WHATSAPP -> blankToNull(recipient.getPhone());
            case PUSH -> jdbc.query("""
                    SELECT d.expo_push_token
                    FROM customer_push_devices d
                    JOIN customers c ON c.id = d.customer_id
                    WHERE c.app_user_id = ? AND c.deleted_at IS NULL AND d.active = TRUE
                    ORDER BY d.last_registered_at DESC, d.id LIMIT 1
                    """, rs -> rs.next() ? rs.getString(1) : null, recipient.getId());
        };
    }

    private NotificationResponse response(NotificationDispatch dispatch) {
        return response(dispatch, notification(dispatch.getNotificationId()),
                template(dispatch.getTemplateId()));
    }

    private NotificationResponse response(NotificationDispatch dispatch, Notification notification,
            NotificationTemplate template) {
        LocalizedNotificationContent content = localized(notification, dispatch.getLocale());
        return new NotificationResponse(dispatch.getId(), notification.getId(), template.getId(),
                template.getCode(), notification.getRecipientUserId(), notification.getType(),
                dispatch.getChannel(), dispatch.getLocale(), content.title(), content.message(),
                dispatch.getStatus(), dispatch.getAttemptCount(),
                dispatch.getStatus() == NotificationDispatchStatus.FAILED
                        ? List.of("RETRY") : List.of(),
                dispatch.getLastError(),
                dispatch.getSentAt(), dispatch.getCreatedAt());
    }

    private static <T> T required(Map<UUID, T> values, UUID id, String resource) {
        T value = values.get(id);
        if (value == null) throw NotFoundOrAccessDeniedException.forResource(resource);
        return value;
    }

    private static LocalizedNotificationContent localized(Notification value, String locale) {
        return locale.equals("ar")
                ? new LocalizedNotificationContent("ar", value.getTitleAr(), value.getMessageAr())
                : new LocalizedNotificationContent("en", value.getTitleEn(), value.getMessageEn());
    }

    private NotificationTemplate template(UUID id) {
        return templates.findById(id).filter(v -> !v.isDeleted())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("notification_template"));
    }

    private Notification notification(UUID id) {
        return notifications.findById(id).filter(v -> !v.isDeleted())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("notification"));
    }

    private NotificationDispatch dispatch(UUID id, CurrentUser user) {
        authorizeHistory(user);
        return dispatches.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("notification"));
    }

    private void authorizeHistory(CurrentUser user) {
        permissions.requireAny(user, ACCESS, RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    private void authorizeTemplate(CurrentUser user) {
        permissions.require(user, "notification.template.manage",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    private void authorizeSend(CurrentUser user) {
        permissions.require(user, "notification.send",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    private void record(CurrentUser user, String action, String type, UUID id) {
        audit.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(), action, type, id));
    }

    private UUID replay(CurrentUser user, String key, String operation, String fingerprint) {
        String safe = safeKey(key);
        return receipts.find(user.ikalCompanyId(), safe).map(value -> {
            if (!value.getOperation().equals(operation) || !value.getFingerprint().equals(fingerprint)) {
                throw new IllegalStateException(
                        "Idempotency-Key was reused with a different notification command");
            }
            return value.getResourceId();
        }).orElse(null);
    }

    private void saveReceipt(CurrentUser user, String key, String operation,
            String fingerprint, UUID resourceId) {
        receipts.save(new NotificationCommandReceipt(user.ikalCompanyId(), safeKey(key), operation,
                fingerprint, resourceId, clock.instant()));
    }

    private static String safeKey(String key) {
        if (key == null || !key.trim().matches("[A-Za-z0-9._:-]{8,128}")) {
            throw new IllegalArgumentException(
                    "Idempotency-Key is required and must be 8-128 safe characters");
        }
        return key.trim();
    }

    private static String fingerprint(String operation, Object value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(
                    (operation + "|" + Objects.toString(value, ""))
                            .getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static Map<String, String> safeVariables(Map<String, String> variables) {
        return variables == null ? Map.of() : Map.copyOf(variables);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String mask(NotificationChannel channel, String value) {
        if (value == null) return null;
        if (channel == NotificationChannel.EMAIL) {
            int at = value.indexOf('@');
            return at > 0 ? value.substring(0, 1) + "***" + value.substring(at) : "***";
        }
        int visible = Math.min(channel == NotificationChannel.PUSH ? 6 : 4, value.length());
        return "***" + value.substring(value.length() - visible);
    }
}
