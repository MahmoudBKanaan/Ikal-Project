package com.ikal.ops.dev.service;

import static com.ikal.ops.dev.dto.DevControlDtos.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.time.AdjustableBusinessClock;
import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.domain.OutboxStatus;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.notification.dto.NotificationManagementDtos.NotificationResponse;
import com.ikal.ops.notification.service.NotificationManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.repository.UserRoleRepository;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@Profile({"dev", "local"})
public class DevControlService {
    private static final String PERMISSION = "system.dev.simulate";
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final UserRoleRepository userRoles;
    private final NotificationManagementService notifications;
    private final OutboxEventRepository outbox;
    private final AdjustableBusinessClock clock;
    private final AuditService audit;

    public DevControlService(JdbcTemplate jdbc, ObjectMapper json, UserRoleRepository userRoles,
            NotificationManagementService notifications, OutboxEventRepository outbox,
            AdjustableBusinessClock clock, AuditService audit) {
        this.jdbc = jdbc; this.json = json; this.userRoles = userRoles;
        this.notifications = notifications; this.outbox = outbox; this.clock = clock; this.audit = audit;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void restorePersistedClockOffset() {
        Long offset = jdbc.queryForObject(
                "SELECT time_offset_seconds FROM dev_control_state WHERE singleton_id = 1", Long.class);
        clock.setOffsetSeconds(offset == null ? 0 : offset);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public ResetResponse reset(String key, CurrentUser user) {
        requireDevAdmin(user);
        return command(user, key, "reset", "reset", ResetResponse.class, () -> {
            int cleared = jdbc.update("DELETE FROM dev_provider_faults WHERE ikal_company_id = ?",
                    user.ikalCompanyId());
            clock.reset();
            jdbc.update("""
                    UPDATE dev_control_state SET time_offset_seconds = 0,
                        reset_generation = reset_generation + 1, updated_at = now()
                    WHERE singleton_id = 1
                    """);
            State state = state();
            ResetResponse response = new ResetResponse(state.seedVersion(), state.generation(),
                    cleared, 0, clock.instant());
            record(user, "dev.environment.reset");
            return response;
        });
    }

    @Transactional(readOnly = true)
    public SeedManifestResponse seedManifest(CurrentUser user) {
        requireDevAdmin(user);
        State state = state();
        List<SeedAlias> aliases = jdbc.query("""
                SELECT u.email, u.user_type,
                       COALESCE(string_agg(DISTINCT r.code, ',' ORDER BY r.code), '') AS roles
                FROM app_users u
                LEFT JOIN user_roles ur ON ur.user_id = u.id AND ur.deleted_at IS NULL
                LEFT JOIN roles r ON r.id = ur.role_id AND r.deleted_at IS NULL
                WHERE u.ikal_company_id = ? AND u.deleted_at IS NULL
                GROUP BY u.id, u.email, u.user_type ORDER BY u.email
                """, (rs, row) -> new SeedAlias(rs.getString("email"), rs.getString("user_type"),
                        split(rs.getString("roles"))), user.ikalCompanyId());
        List<String> brands = jdbc.query("""
                SELECT brand_code FROM brands
                WHERE ikal_company_id = ? AND deleted_at IS NULL
                ORDER BY brand_code
                """, (rs, row) -> rs.getString(1), user.ikalCompanyId());
        return new SeedManifestResponse(state.seedVersion(), state.generation(), clock.instant(),
                List.copyOf(aliases), List.copyOf(brands),
                List.of("password", "token", "secret", "providerCredential", "rawPayload"));
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public NotificationResponse deliverMessage(UUID id, String key, CurrentUser user) {
        requireDevAdmin(user);
        return command(user, key, "message-deliver", id, NotificationResponse.class, () -> {
            NotificationResponse response = notifications.devDeliver(id, user);
            record(user, "dev.message.delivered");
            return response;
        });
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public NotificationResponse failMessage(UUID id, MessageFailureRequest request,
            String key, CurrentUser user) {
        requireDevAdmin(user);
        String reason = request == null || request.reason() == null || request.reason().isBlank()
                ? "Simulated provider failure" : request.reason().trim();
        return command(user, key, "message-fail", id + "|" + reason,
                NotificationResponse.class, () -> {
                    NotificationResponse response = notifications.devFail(id, reason, user);
                    record(user, "dev.message.failed");
                    return response;
                });
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public OutboxRunResponse runOutbox(String key, CurrentUser user) {
        requireDevAdmin(user);
        return command(user, key, "outbox-run", "due", OutboxRunResponse.class, () -> {
            Instant now = clock.instant();
            List<OutboxEvent> due = outbox
                    .findAllByStatusInAndNextAttemptAtLessThanEqualAndDeletedAtIsNullOrderByNextAttemptAtAscCreatedAtAsc(
                            List.of(OutboxStatus.PENDING, OutboxStatus.FAILED), now, PageRequest.of(0, 100));
            int published = 0, failed = 0, dead = 0;
            for (OutboxEvent event : due) {
                event.claim(now);
                Fault fault = consumeFault(user.ikalCompanyId(), event.getAggregateType(), event.getEventType());
                if (fault == null) { event.markPublished(); published++; }
                else if (fault.mode() == FaultMode.DEAD_LETTER) {
                    event.deadLetter(fault.reason(), now); dead++;
                } else {
                    event.scheduleRetry(now.plusSeconds(fault.mode() == FaultMode.TIMEOUT ? 300 : 60));
                    failed++;
                }
                outbox.save(event);
            }
            OutboxRunResponse response = new OutboxRunResponse(due.size(), published, failed, dead, now);
            record(user, "dev.outbox.run");
            return response;
        });
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public TimeAdvanceResponse advanceTime(TimeAdvanceRequest request, String key, CurrentUser user) {
        requireDevAdmin(user);
        return command(user, key, "time-advance", request, TimeAdvanceResponse.class, () -> {
            long offset = clock.advance(Duration.ofSeconds(request.seconds()));
            jdbc.update("UPDATE dev_control_state SET time_offset_seconds = ?, updated_at = now() WHERE singleton_id = 1",
                    offset);
            record(user, "dev.time.advanced");
            return new TimeAdvanceResponse(offset, clock.instant());
        });
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public ProviderFaultResponse configureFault(ProviderFaultRequest request, String key, CurrentUser user) {
        requireDevAdmin(user);
        return command(user, key, "provider-fault-create", request, ProviderFaultResponse.class, () -> {
            jdbc.update("""
                    UPDATE dev_provider_faults SET active = FALSE, updated_at = now()
                    WHERE ikal_company_id = ? AND lower(provider) = lower(?)
                      AND COALESCE(lower(operation), '') = COALESCE(lower(?), '') AND active
                    """, user.ikalCompanyId(), request.provider(), blank(request.operation()));
            UUID id = UUID.randomUUID();
            Instant now = clock.instant();
            jdbc.update("""
                    INSERT INTO dev_provider_faults
                      (id, ikal_company_id, provider, operation, mode, remaining_calls,
                       reason, active, created_at, created_by, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, TRUE, ?, ?, ?)
                    """, id, user.ikalCompanyId(), request.provider(), blank(request.operation()),
                    request.mode().name(), request.remainingCalls(), request.reason().trim(),
                    Timestamp.from(now), user.userId(), Timestamp.from(now));
            record(user, "dev.provider_fault.configured");
            return new ProviderFaultResponse(id, request.provider(), blank(request.operation()), request.mode(),
                    request.remainingCalls(), request.reason().trim(), true, now);
        });
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public ClearFaultsResponse clearFaults(String provider, String key, CurrentUser user) {
        requireDevAdmin(user);
        String normalized = blank(provider);
        if (normalized != null && !normalized.matches("[A-Za-z][A-Za-z0-9_.:-]{0,119}"))
            throw new IllegalArgumentException("provider is invalid");
        return command(user, key, "provider-fault-clear", Objects.toString(normalized, "all"),
                ClearFaultsResponse.class, () -> {
                    int count = normalized == null
                            ? jdbc.update("UPDATE dev_provider_faults SET active = FALSE, updated_at = now() WHERE ikal_company_id = ? AND active", user.ikalCompanyId())
                            : jdbc.update("UPDATE dev_provider_faults SET active = FALSE, updated_at = now() WHERE ikal_company_id = ? AND lower(provider) = lower(?) AND active", user.ikalCompanyId(), normalized);
                    record(user, "dev.provider_faults.cleared");
                    return new ClearFaultsResponse(count);
                });
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public SecurityEventGenerationResponse generateSecurityEvent(
            SecurityEventGenerationRequest request, String key, CurrentUser user) {
        requireDevAdmin(user);
        return command(user, key, "security-event-generate", request,
                SecurityEventGenerationResponse.class, () -> {
                    String eventType = switch (request.scenario()) {
                        case PERMISSION_PROBE -> "REPEATED_PERMISSION_DENIED";
                        case RATE_LIMIT_ABUSE -> "API_RATE_LIMIT_ABUSE";
                        case REVOKED_SESSION_USE -> "REVOKED_SESSION_REUSE";
                    };
                    String risk = switch (request.scenario()) {
                        case PERMISSION_PROBE -> "MEDIUM";
                        case RATE_LIMIT_ABUSE -> "HIGH";
                        case REVOKED_SESSION_USE -> "CRITICAL";
                    };
                    UUID id = UUID.randomUUID();
                    Instant createdAt = clock.instant();
                    jdbc.update("""
                            INSERT INTO security_events
                              (id, ikal_company_id, actor_user_id, event_type, risk_level,
                               details_json, created_at)
                            VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), ?)
                            """, id, user.ikalCompanyId(), user.userId(), eventType, risk,
                            "{\"source\":\"DEV_CONTROL\",\"scenario\":\"" + request.scenario() + "\"}",
                            Timestamp.from(createdAt));
                    audit.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(),
                            "dev.security_event.generated", "SECURITY_EVENT", id));
                    return new SecurityEventGenerationResponse(
                            id, request.scenario(), eventType, risk, createdAt);
                });
    }

    private void requireDevAdmin(CurrentUser user) {
        if (!user.hasPermission(PERMISSION)
                || !userRoles.hasActiveDevSuperAdminRole(user.userId(), user.ikalCompanyId())) {
            throw new AccessDeniedException("DEV_SUPER_ADMIN role is required");
        }
    }

    private State state() {
        return jdbc.queryForObject("SELECT seed_version, reset_generation FROM dev_control_state WHERE singleton_id = 1",
                (rs, row) -> new State(rs.getString(1), rs.getLong(2)));
    }

    private Fault consumeFault(UUID companyId, String provider, String operation) {
        List<Fault> values = jdbc.query("""
                SELECT id, mode, remaining_calls, reason FROM dev_provider_faults
                WHERE ikal_company_id = ? AND active
                  AND (lower(provider) = lower(?) OR lower(provider) = 'all')
                  AND (operation IS NULL OR lower(operation) = lower(?))
                ORDER BY CASE WHEN lower(provider) = lower(?) THEN 0 ELSE 1 END, created_at LIMIT 1
                FOR UPDATE
                """, (rs, row) -> new Fault((UUID) rs.getObject(1), FaultMode.valueOf(rs.getString(2)),
                        (Integer) rs.getObject(3), rs.getString(4)),
                companyId, provider, operation, provider);
        if (values.isEmpty()) return null;
        Fault fault = values.getFirst();
        if (fault.remaining() != null) {
            jdbc.update("""
                    UPDATE dev_provider_faults
                    SET remaining_calls = CASE WHEN remaining_calls > 1 THEN remaining_calls - 1 ELSE remaining_calls END,
                        active = remaining_calls > 1, updated_at = now() WHERE id = ?
                    """, fault.id());
        }
        return fault;
    }

    private <T> T command(CurrentUser user, String key, String operation, Object request,
            Class<T> responseType, Supplier<T> action) {
        String safeKey = safeKey(key);
        String fingerprint = fingerprint(operation, request);
        try {
            Map<String, Object> receipt = jdbc.queryForMap("""
                    SELECT operation, request_fingerprint, response_json::text AS response
                    FROM dev_command_receipts WHERE ikal_company_id = ? AND idempotency_key = ?
                    """, user.ikalCompanyId(), safeKey);
            if (!operation.equals(receipt.get("operation")) || !fingerprint.equals(receipt.get("request_fingerprint")))
                throw new IllegalStateException("Idempotency-Key was reused with a different dev command");
            return read((String) receipt.get("response"), responseType);
        } catch (EmptyResultDataAccessException ignored) {
            T response = action.get();
            String encoded = write(response);
            jdbc.update("""
                    INSERT INTO dev_command_receipts
                      (ikal_company_id, idempotency_key, operation, request_fingerprint, response_json)
                    VALUES (?, ?, ?, ?, CAST(? AS jsonb))
                    """, user.ikalCompanyId(), safeKey, operation, fingerprint, encoded);
            return response;
        }
    }

    private void record(CurrentUser user, String action) {
        audit.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(), action,
                "DEV_CONTROL", user.userId()));
    }
    private String write(Object value) { try { return json.writeValueAsString(value); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Unable to store dev command receipt", e); } }
    private <T> T read(String value, Class<T> type) { try { return json.readValue(value, type); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Unable to read dev command receipt", e); } }
    private static String safeKey(String value) {
        if (value == null || !value.trim().matches("[A-Za-z0-9._:-]{8,128}"))
            throw new IllegalArgumentException("Idempotency-Key is required and must be 8-128 safe characters");
        return value.trim();
    }
    private static String fingerprint(String operation, Object value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(
                (operation + "|" + Objects.toString(value, "")).getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private static String blank(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static List<String> split(String value) { return value == null || value.isBlank() ? List.of() : List.of(value.split(",")); }
    private record State(String seedVersion, long generation) {}
    private record Fault(UUID id, FaultMode mode, Integer remaining, String reason) {}
}
