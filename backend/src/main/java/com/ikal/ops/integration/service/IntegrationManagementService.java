package com.ikal.ops.integration.service;

import static com.ikal.ops.integration.dto.IntegrationManagementDtos.*;

import com.ikal.ops.audit.*;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.api.*;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.integration.domain.*;
import com.ikal.ops.integration.repository.*;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.security.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class IntegrationManagementService {
    private static final List<String> READ_ACCESS =
            List.of("integration.read", "integration.manage", "platform_order.manage");
    private static final List<String> MANAGE_ACCESS =
            List.of("integration.manage", "platform_order.manage");
    private final IntegrationProviderRepository providers;
    private final IntegrationAccountRepository accounts;
    private final OutboxEventRepository outbox;
    private final InboxEventRepository inbox;
    private final IntegrationCommandReceiptRepository receipts;
    private final LegalEntityRepository legalEntities;
    private final BrandRepository brands;
    private final PermissionService permissions;
    private final AuditService audit;
    private final Environment environment;
    private final Clock clock;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    public IntegrationManagementService(IntegrationProviderRepository providers,
            IntegrationAccountRepository accounts, OutboxEventRepository outbox,
            InboxEventRepository inbox, IntegrationCommandReceiptRepository receipts,
            LegalEntityRepository legalEntities, BrandRepository brands,
            PermissionService permissions, AuditService audit, Environment environment, Clock clock,
            org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.providers = providers;
        this.accounts = accounts;
        this.outbox = outbox;
        this.inbox = inbox;
        this.receipts = receipts;
        this.legalEntities = legalEntities;
        this.brands = brands;
        this.permissions = permissions;
        this.audit = audit;
        this.environment = environment;
        this.clock = clock;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProviderResponse> providers(PaginationRequest page, CurrentUser user) {
        authorizeRead(user);
        return PageResponse.from(providers.findAllByDeletedAtIsNullOrderByCodeAsc(page.toPageable()),
                ProviderResponse::from);
    }

    @Transactional(readOnly = true)
    public PageResponse<AccountResponse> accounts(PaginationRequest page, CurrentUser user) {
        authorizeRead(user);
        return PageResponse.from(accounts
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByDisplayNameAsc(
                        user.ikalCompanyId(), page.toPageable()), AccountResponse::from);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public AccountResponse createAccount(CreateAccountRequest request, String key, CurrentUser user) {
        authorizeManage(user);
        String fingerprint = fingerprint("account-create", request);
        UUID replay = replay(user, key, "account-create", fingerprint);
        if (replay != null) return AccountResponse.from(account(replay, user));
        IntegrationProvider provider = provider(request.providerId());
        if (!provider.isActive()) throw new IllegalStateException("integration provider is inactive");
        validateScope(request.legalEntityId(), request.brandId(), user);
        if (accounts.existsByProviderIdAndExternalAccountIdAndDeletedAtIsNull(
                provider.getId(), request.externalAccountId().trim())) {
            throw new IllegalStateException("integration account already exists");
        }
        IntegrationAccount account = new IntegrationAccount(user.ikalCompanyId(), provider.getId(),
                request.legalEntityId(), request.brandId(), request.externalAccountId(),
                request.displayName(), request.credentialSecretRef());
        if (request.status() != null) account.changeStatus(request.status());
        account.markCreated(user.userId());
        accounts.save(account);
        saveReceipt(user, key, "account-create", fingerprint, account.getId());
        record(user, "integration.account.created", "INTEGRATION_ACCOUNT", account.getId());
        return AccountResponse.from(account);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public AccountResponse updateAccount(UUID id, UpdateAccountRequest request,
            String key, CurrentUser user) {
        authorizeManage(user);
        String fingerprint = fingerprint("account-update:" + id, request);
        UUID replay = replay(user, key, "account-update", fingerprint);
        IntegrationAccount account = account(replay == null ? id : replay, user);
        if (replay != null) return AccountResponse.from(account);
        requireUpdate(request);
        UUID legalEntityId = request.legalEntityId() == null
                ? account.getLegalEntityId() : request.legalEntityId();
        UUID brandId = request.brandId() == null ? account.getBrandId() : request.brandId();
        validateScope(legalEntityId, brandId, user);
        if (request.displayName() != null) account.rename(request.displayName());
        if (request.legalEntityId() != null || request.brandId() != null) {
            account.changeScope(legalEntityId, brandId);
        }
        if (request.credentialSecretRef() != null) {
            account.rotateCredential(request.credentialSecretRef());
        }
        if (request.status() != null) account.changeStatus(request.status());
        account.markUpdated(user.userId());
        accounts.save(account);
        saveReceipt(user, key, "account-update", fingerprint, account.getId());
        record(user, "integration.account.updated", "INTEGRATION_ACCOUNT", account.getId());
        return AccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public IntegrationHealthResponse health(CurrentUser user) {
        authorizeRead(user);
        Set<String> faultedProviders = activeFaultedProviders(user.ikalCompanyId());
        List<IntegrationAccount> companyAccounts = accounts
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByDisplayNameAsc(user.ikalCompanyId());
        List<ProviderHealthResponse> providerHealth = providers
                .findAllByDeletedAtIsNullOrderByCodeAsc().stream().map(provider -> {
                    long active = companyAccounts.stream().filter(account ->
                            account.getProviderId().equals(provider.getId())
                                    && account.getStatus() == IntegrationAccountStatus.ACTIVE).count();
                    long errors = companyAccounts.stream().filter(account ->
                            account.getProviderId().equals(provider.getId())
                                    && account.getStatus() == IntegrationAccountStatus.ERROR).count();
                    boolean faulted = faultedProviders.contains("all")
                            || faultedProviders.contains(provider.getCode().toLowerCase(Locale.ROOT));
                    String status = !provider.isActive() ? "DISABLED"
                            : errors > 0 || faulted ? "DEGRADED" : "HEALTHY";
                    return new ProviderHealthResponse(provider.getId(), provider.getCode(), status,
                            active, errors);
                }).toList();
        long failed = outbox.countByStatusAndDeletedAtIsNull(OutboxStatus.FAILED);
        long dead = outbox.countByStatusAndDeletedAtIsNull(OutboxStatus.DEAD_LETTER);
        long inboxFailed = inbox.countByStatusAndDeletedAtIsNull(InboxStatus.FAILED);
        String status = failed + dead + inboxFailed > 0 || !faultedProviders.isEmpty()
                ? "DEGRADED" : "UP";
        String profile = environment.getActiveProfiles().length == 0
                ? "default" : String.join(",", environment.getActiveProfiles());
        return new IntegrationHealthResponse(status, profile, clock.instant(), failed, dead,
                inboxFailed, providerHealth);
    }

    @Transactional(readOnly = true)
    public PageResponse<OutboxSummaryResponse> outbox(PaginationRequest page, CurrentUser user) {
        authorizeRead(user);
        return PageResponse.from(outbox.findAllByDeletedAtIsNullOrderByCreatedAtDesc(page.toPageable()),
                OutboxSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public OutboxDetailResponse outboxDetail(UUID id, CurrentUser user) {
        authorizeRead(user);
        OutboxEvent event = outboxEvent(id);
        boolean rawAuthorized = permissions.hasPermission(user, "integration.payload.raw.read",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        return new OutboxDetailResponse(OutboxSummaryResponse.from(event), true, rawAuthorized,
                rawAuthorized ? event.getPayloadJson() : null, event.getDeadLetteredAt(),
                event.getDeadLetterReason());
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public OutboxSummaryResponse retryOutbox(UUID id, String key, CurrentUser user) {
        authorizeManage(user);
        String fingerprint = fingerprint("outbox-retry:" + id, id);
        UUID replay = replay(user, key, "outbox-retry", fingerprint);
        OutboxEvent event = outboxEvent(replay == null ? id : replay);
        if (replay == null) {
            event.retryNow(clock.instant());
            event.markUpdated(user.userId());
            outbox.save(event);
            saveReceipt(user, key, "outbox-retry", fingerprint, event.getId());
            record(user, "integration.outbox.retry_scheduled", "OUTBOX_EVENT", event.getId());
        }
        return OutboxSummaryResponse.from(event);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public OutboxSummaryResponse deadLetterOutbox(UUID id, DeadLetterRequest request,
            String key, CurrentUser user) {
        authorizeManage(user);
        String fingerprint = fingerprint("outbox-dead-letter:" + id, request);
        UUID replay = replay(user, key, "outbox-dead-letter", fingerprint);
        OutboxEvent event = outboxEvent(replay == null ? id : replay);
        if (replay == null) {
            event.deadLetter(request.reason(), clock.instant());
            event.markUpdated(user.userId());
            outbox.save(event);
            saveReceipt(user, key, "outbox-dead-letter", fingerprint, event.getId());
            record(user, "integration.outbox.dead_lettered", "OUTBOX_EVENT", event.getId());
        }
        return OutboxSummaryResponse.from(event);
    }

    @Transactional(readOnly = true)
    public PageResponse<InboxSummaryResponse> inbox(PaginationRequest page, CurrentUser user) {
        authorizeRead(user);
        return PageResponse.from(inbox.findAllByDeletedAtIsNullOrderByReceivedAtDesc(page.toPageable()),
                InboxSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public InboxDetailResponse inboxDetail(UUID id, CurrentUser user) {
        authorizeRead(user);
        InboxEvent event = inbox.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("inbox_event"));
        return new InboxDetailResponse(InboxSummaryResponse.from(event), event.getPayloadHash(), false);
    }

    private IntegrationProvider provider(UUID id) {
        return providers.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("integration_provider"));
    }

    private IntegrationAccount account(UUID id, CurrentUser user) {
        return accounts.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("integration_account"));
    }

    private OutboxEvent outboxEvent(UUID id) {
        return outbox.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("outbox_event"));
    }

    private void validateScope(UUID legalEntityId, UUID brandId, CurrentUser user) {
        LegalEntity legalEntity = legalEntityId == null ? null : legalEntities.findAccessibleById(legalEntityId)
                .filter(value -> value.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("legal_entity"));
        Brand brand = brandId == null ? null : brands.findAccessibleById(brandId)
                .filter(value -> value.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        if (legalEntity != null && brand != null && brand.getLegalEntityId() != null
                && !brand.getLegalEntityId().equals(legalEntity.getId())) {
            throw new IllegalArgumentException("brand does not belong to legal entity");
        }
    }

    private void authorizeRead(CurrentUser user) {
        permissions.requireAny(user, READ_ACCESS, RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    private void authorizeManage(CurrentUser user) {
        permissions.requireAny(user, MANAGE_ACCESS, RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    private Set<String> activeFaultedProviders(UUID companyId) {
        return Set.copyOf(jdbc.query("""
                SELECT DISTINCT lower(provider) FROM dev_provider_faults
                WHERE ikal_company_id = ? AND active
                """, (rs, row) -> rs.getString(1), companyId));
    }

    private void record(CurrentUser user, String action, String type, UUID id) {
        audit.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(), action, type, id));
    }

    private UUID replay(CurrentUser user, String key, String operation, String fingerprint) {
        String safe = safeKey(key);
        return receipts.findByIkalCompanyIdAndIdempotencyKey(user.ikalCompanyId(), safe).map(value -> {
            if (!value.getOperation().equals(operation)
                    || !value.getRequestFingerprint().equals(fingerprint)) {
                throw new IllegalStateException("Idempotency-Key was reused with a different integration command");
            }
            return value.getResourceId();
        }).orElse(null);
    }

    private void saveReceipt(CurrentUser user, String key, String operation,
            String fingerprint, UUID resourceId) {
        receipts.save(new IntegrationCommandReceipt(user.ikalCompanyId(), safeKey(key), operation,
                fingerprint, resourceId, clock.instant()));
    }

    private static void requireUpdate(UpdateAccountRequest request) {
        if (request.legalEntityId() == null && request.brandId() == null
                && request.displayName() == null && request.credentialSecretRef() == null
                && request.status() == null) {
            throw new IllegalArgumentException("at least one integration account field is required");
        }
    }

    private static String safeKey(String key) {
        if (key == null || !key.trim().matches("[A-Za-z0-9._:-]{8,128}")) {
            throw new IllegalArgumentException("Idempotency-Key is required and must be 8-128 safe characters");
        }
        return key.trim();
    }

    private static String fingerprint(String operation, Object value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(
                    (operation + "|" + Objects.toString(value, "")).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
