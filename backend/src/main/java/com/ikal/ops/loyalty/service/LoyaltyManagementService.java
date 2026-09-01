package com.ikal.ops.loyalty.service;

import static com.ikal.ops.loyalty.dto.LoyaltyDtos.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoyaltyManagementService {
    private static final String READ = "loyalty.account.read";
    private static final String MANAGE = "loyalty.manage";
    private static final String WALLET_ADJUST = "wallet.adjust";
    private static final Set<String> TIER_BENEFIT_KEYS = Set.of(
            "pointsMultiplier", "orderDiscountPercent", "birthdayBonusPoints",
            "freeDelivery", "exclusiveOffers", "prioritySupport",
            "descriptionEn", "descriptionAr");
    private final JdbcTemplate jdbc;
    private final PermissionService permissions;
    private final AuditService audit;
    private final ObjectMapper json;

    public LoyaltyManagementService(JdbcTemplate jdbc, PermissionService permissions,
            AuditService audit, ObjectMapper json) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.permissions = Objects.requireNonNull(permissions);
        this.audit = Objects.requireNonNull(audit);
        this.json = Objects.requireNonNull(json);
    }

    @Transactional(readOnly = true)
    public List<RuleResponse> rules(String status, String type, CurrentUser user) {
        require(user, READ, MANAGE);
        return jdbc.query("""
                SELECT * FROM loyalty_rules WHERE ikal_company_id=?
                  AND (CAST(? AS VARCHAR) IS NULL OR status=CAST(? AS VARCHAR))
                  AND (CAST(? AS VARCHAR) IS NULL OR rule_type=CAST(? AS VARCHAR))
                ORDER BY code, rule_version DESC
                """, this::rule, user.ikalCompanyId(), blank(status), blank(status),
                blank(type), blank(type));
    }

    @Transactional(readOnly = true)
    public RuleResponse rule(UUID id, CurrentUser user) {
        require(user, READ, MANAGE);
        return findRule(id, user.ikalCompanyId());
    }

    @Transactional
    public RuleResponse createRule(RuleWriteRequest request, CurrentUser user) {
        require(user, MANAGE);
        validateRule(request);
        UUID id = UUID.randomUUID();
        Integer nextVersion = jdbc.queryForObject("""
                SELECT COALESCE(max(rule_version),0)+1 FROM loyalty_rules
                WHERE ikal_company_id=? AND code=?
                """, Integer.class, user.ikalCompanyId(), code(request.code()));
        insertRule(id, request, nextVersion == null ? 1 : nextVersion, user);
        record(user, "loyalty.rule.created", id);
        return findRule(id, user.ikalCompanyId());
    }

    @Transactional
    public RuleResponse updateRule(UUID id, RuleWriteRequest request, CurrentUser user) {
        require(user, MANAGE);
        validateRule(request);
        RuleResponse existing = findRule(id, user.ikalCompanyId());
        if (request.version() == null || request.version() != existing.version())
            throw new jakarta.persistence.OptimisticLockException("Loyalty rule version is stale");
        if (!existing.code().equals(code(request.code())))
            throw new IllegalArgumentException("code is immutable");
        if ("ACTIVE".equals(existing.status())) {
            UUID replacement = UUID.randomUUID();
            insertRule(replacement, request, existing.ruleVersion() + 1, user);
            record(user, "loyalty.rule.version.created", replacement);
            return findRule(replacement, user.ikalCompanyId());
        }
        jdbc.update("""
                UPDATE loyalty_rules SET brand_id=?,sales_channel_id=?,name_en=?,name_ar=?,
                    rule_type=?,points_per_sar=?,sar_per_point=?,minimum_points=?,expiry_days=?,
                    scope_type=?,scope_id=?,valid_from=?,valid_to=?,updated_at=now(),updated_by=?,
                    version=version+1 WHERE id=? AND ikal_company_id=? AND version=?
                """, request.brandId(), request.salesChannelId(), request.nameEn().trim(),
                request.nameAr().trim(), request.ruleType(), request.pointsPerSar(),
                request.sarPerPoint(), defaultLong(request.minimumPoints()), request.expiryDays(),
                request.scopeType(), request.scopeId(), dbTime(request.validFrom()), dbTime(request.validTo()),
                user.userId(), id, user.ikalCompanyId(), request.version());
        record(user, "loyalty.rule.updated", id);
        return findRule(id, user.ikalCompanyId());
    }

    @Transactional
    public RuleResponse transitionRule(UUID id, boolean active, TransitionRequest request,
            CurrentUser user) {
        require(user, MANAGE);
        RuleResponse existing = findRule(id, user.ikalCompanyId());
        if (request.version() != existing.version())
            throw new jakarta.persistence.OptimisticLockException("Loyalty rule version is stale");
        if (active && existing.validTo() != null && !existing.validTo().isAfter(Instant.now()))
            throw new IllegalStateException("Expired loyalty rule cannot be activated");
        if (active) {
            jdbc.update("""
                    UPDATE loyalty_rules SET status='INACTIVE',updated_at=now(),updated_by=?,
                        version=version+1 WHERE ikal_company_id=? AND code=? AND status='ACTIVE'
                        AND id<>?
                    """, user.userId(), user.ikalCompanyId(), existing.code(), id);
        }
        jdbc.update("""
                UPDATE loyalty_rules SET status=?,updated_at=now(),updated_by=?,version=version+1
                WHERE id=? AND ikal_company_id=? AND version=?
                """, active ? "ACTIVE" : "INACTIVE", user.userId(), id,
                user.ikalCompanyId(), request.version());
        record(user, active ? "loyalty.rule.activated" : "loyalty.rule.deactivated", id);
        return findRule(id, user.ikalCompanyId());
    }

    @Transactional(readOnly = true)
    public List<TierResponse> tiers(CurrentUser user) {
        require(user, READ, MANAGE);
        return jdbc.query("""
                SELECT * FROM loyalty_tiers WHERE ikal_company_id=?
                ORDER BY threshold_points,id
                """, this::tier, user.ikalCompanyId());
    }

    @Transactional
    public TierResponse createTier(TierCreateRequest request, CurrentUser user) {
        require(user, MANAGE);
        validateBenefits(request.benefits());
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO loyalty_tiers
                  (id,ikal_company_id,code,name_en,name_ar,threshold_points,benefits,
                   created_by,updated_by)
                VALUES (?,?,?,?,?,?,?::jsonb,?,?)
                """, id, user.ikalCompanyId(), code(request.code()), request.nameEn().trim(),
                request.nameAr().trim(), request.thresholdPoints(), writeJson(request.benefits()),
                user.userId(), user.userId());
        record(user, "loyalty.tier.created", id);
        return findTier(id, user.ikalCompanyId());
    }

    @Transactional
    public TierResponse updateTier(UUID id, TierWriteRequest request, CurrentUser user) {
        require(user, MANAGE);
        validateBenefits(request.benefits());
        TierResponse existing = findTier(id, user.ikalCompanyId());
        if (request.version() != existing.version())
            throw new jakarta.persistence.OptimisticLockException("Loyalty tier version is stale");
        jdbc.update("""
                UPDATE loyalty_tiers SET code=?,name_en=?,name_ar=?,threshold_points=?,
                    benefits=?::jsonb,updated_at=now(),updated_by=?,version=version+1
                WHERE id=? AND ikal_company_id=? AND version=?
                """, code(request.code()), request.nameEn().trim(), request.nameAr().trim(),
                request.thresholdPoints(), writeJson(request.benefits()), user.userId(), id,
                user.ikalCompanyId(), request.version());
        record(user, "loyalty.tier.updated", id);
        return findTier(id, user.ikalCompanyId());
    }

    @Transactional
    public LoyaltyAccountResponse loyaltyAccount(UUID customerId, CurrentUser user) {
        require(user, READ, MANAGE);
        UUID accountId = loyaltyAccountId(customerId, user.ikalCompanyId());
        return loyaltyAccount(accountId, customerId, user.ikalCompanyId());
    }

    @Transactional
    public WalletAccountResponse walletAccount(UUID customerId, CurrentUser user) {
        require(user, READ, WALLET_ADJUST);
        UUID accountId = walletAccountId(customerId, user.ikalCompanyId());
        return walletAccount(accountId, customerId, user.ikalCompanyId());
    }

    @Transactional(readOnly = true)
    public List<LoyaltyCustomerOption> searchCustomers(String query, CurrentUser user) {
        require(user, READ, MANAGE, WALLET_ADJUST);
        String normalized = blank(query);
        return jdbc.query("""
                SELECT id,full_name,phone,status
                FROM customers
                WHERE ikal_company_id=? AND deleted_at IS NULL
                  AND (CAST(? AS VARCHAR) IS NULL OR normalized_search_text ILIKE
                       '%' || ikal_normalize_arabic_search(CAST(? AS VARCHAR)) || '%')
                ORDER BY full_name,id
                LIMIT 20
                """, (rs, row) -> new LoyaltyCustomerOption(
                        rs.getObject("id", UUID.class), rs.getString("full_name"),
                        maskPhone(rs.getString("phone")), rs.getString("status")),
                user.ikalCompanyId(), normalized, normalized);
    }

    @Transactional
    public LoyaltyAccountResponse adjustPoints(UUID customerId, PointsAdjustmentRequest request,
            CurrentUser user) {
        require(user, "loyalty.points.adjust", MANAGE);
        if (!"CONFIRM".equals(request.confirmation()))
            throw new IllegalArgumentException("confirmation must equal CONFIRM");
        if (request.points() == 0) throw new IllegalArgumentException("points must not be zero");
        postPoints(customerId, request.transactionType(), request.points(), request.sourceType(),
                request.sourceId(), request.reason(), request.auditReference(), request.expiresAt(), user);
        record(user, "loyalty.points.adjusted", customerId);
        return loyaltyAccount(customerId, user);
    }

    @Transactional
    public LoyaltyAccountResponse earn(UUID customerId, PointsEventRequest request, CurrentUser user) {
        require(user, MANAGE);
        postPoints(customerId, "EARN", request.points(), request.sourceType(), request.sourceId(),
                request.reason(), request.auditReference(), request.expiresAt(), user);
        record(user, "loyalty.points.earned", customerId);
        return loyaltyAccount(customerId, user);
    }

    @Transactional
    public LoyaltyAccountResponse redeem(UUID customerId, PointsEventRequest request, CurrentUser user) {
        require(user, MANAGE);
        postPoints(customerId, "REDEEM", -request.points(), request.sourceType(), request.sourceId(),
                request.reason(), request.auditReference(), null, user);
        record(user, "loyalty.points.redeemed", customerId);
        return loyaltyAccount(customerId, user);
    }

    @Transactional
    public LoyaltyAccountResponse refundPoints(UUID customerId, PointsEventRequest request,
            CurrentUser user) {
        require(user, MANAGE);
        postPoints(customerId, "REFUND", request.points(), request.sourceType(), request.sourceId(),
                request.reason(), request.auditReference(), request.expiresAt(), user);
        record(user, "loyalty.points.refunded", customerId);
        return loyaltyAccount(customerId, user);
    }

    @Transactional
    public int expireDue(Instant asOf, CurrentUser user) {
        require(user, MANAGE);
        jdbc.queryForObject("SELECT pg_advisory_xact_lock(hashtext(?))",
                Object.class, "loyalty-expiry-" + user.ikalCompanyId());
        List<CreditLot> due = jdbc.query("""
                SELECT credit.id,credit.account_id,
                       credit.points-COALESCE(sum(allocation.points),0) remaining
                FROM loyalty_transactions credit
                LEFT JOIN loyalty_point_allocations allocation
                  ON allocation.credit_transaction_id=credit.id
                WHERE credit.ikal_company_id=? AND credit.points>0
                  AND credit.expires_at IS NOT NULL AND credit.expires_at<=?
                GROUP BY credit.id HAVING credit.points-COALESCE(sum(allocation.points),0)>0
                ORDER BY credit.expires_at,credit.id
                """, (rs, row) -> new CreditLot(rs.getObject("id", UUID.class),
                        rs.getObject("account_id", UUID.class), rs.getLong("remaining")),
                user.ikalCompanyId(), dbTime(asOf));
        for (CreditLot lot : due) {
            UUID debitId = UUID.randomUUID();
            jdbc.update("""
                    INSERT INTO loyalty_transactions
                      (id,ikal_company_id,account_id,transaction_type,points,source_type,
                       source_id,reason,audit_reference,occurred_at,created_by)
                    VALUES (?,?,?,'EXPIRE',?,'EXPIRY',?,'Scheduled points expiry',?,?,?)
                    """, debitId, user.ikalCompanyId(), lot.accountId(), -lot.remaining(),
                    lot.creditId().toString(), "EXPIRY-" + lot.creditId(), dbTime(asOf), user.userId());
            jdbc.update("""
                    INSERT INTO loyalty_point_allocations
                      (debit_transaction_id,credit_transaction_id,points)
                    VALUES (?,?,?)
                    """, debitId, lot.creditId(), lot.remaining());
            synchronizeLoyaltySummary(lot.accountId());
        }
        if (!due.isEmpty()) record(user, "loyalty.points.expired", user.ikalCompanyId());
        return due.size();
    }

    @Transactional
    public WalletAccountResponse adjustWallet(UUID customerId, WalletAdjustmentRequest request,
            CurrentUser user) {
        require(user, WALLET_ADJUST);
        if (!"CONFIRM".equals(request.confirmation()))
            throw new IllegalArgumentException("confirmation must equal CONFIRM");
        postWallet(customerId, request.transactionType(), request.amount(), request.sourceType(),
                request.sourceId(), request.reason(), request.auditReference(), user);
        record(user, "wallet.balance.adjusted", customerId);
        return walletAccount(customerId, user);
    }

    @Transactional
    public WalletAccountResponse refundWallet(UUID customerId, WalletEventRequest request,
            CurrentUser user) {
        require(user, WALLET_ADJUST);
        postWallet(customerId, "REFUND", request.amount(), request.sourceType(), request.sourceId(),
                request.reason(), request.auditReference(), user);
        record(user, "wallet.refunded", customerId);
        return walletAccount(customerId, user);
    }

    @Transactional
    public ReconciliationResponse reconcile(UUID customerId, CurrentUser user) {
        require(user, READ, MANAGE, WALLET_ADJUST);
        LoyaltyAccountResponse loyalty = loyaltyAccount(customerId, user);
        WalletAccountResponse wallet = walletAccount(customerId, user);
        Long stored = jdbc.queryForObject("""
                SELECT points_balance FROM customer_loyalty_accounts
                WHERE id=?
                """, Long.class, loyalty.accountId());
        return new ReconciliationResponse(customerId, loyalty.pointsBalance(),
                stored == null ? 0 : stored, stored != null && stored == loyalty.pointsBalance(),
                wallet.balance(), wallet.reconciled(), Instant.now());
    }

    private void postPoints(UUID customerId, String type, long points, String sourceType,
            String sourceId, String reason, String auditReference, Instant expiresAt,
            CurrentUser user) {
        UUID accountId = loyaltyAccountId(customerId, user.ikalCompanyId());
        jdbc.queryForObject("SELECT id FROM customer_loyalty_accounts WHERE id=? FOR UPDATE",
                UUID.class, accountId);
        Long balance = jdbc.queryForObject("""
                SELECT points_balance FROM loyalty_account_balances WHERE account_id=?
                """, Long.class, accountId);
        if ((balance == null ? 0 : balance) + points < 0)
            throw new IllegalStateException("Insufficient loyalty points");
        UUID transactionId = UUID.randomUUID();
        try {
            jdbc.update("""
                    INSERT INTO loyalty_transactions
                      (id,ikal_company_id,account_id,transaction_type,points,source_type,source_id,
                       reason,audit_reference,expires_at,created_by)
                    VALUES (?,?,?,?,?,?,?,?,?,?,?)
                    """, transactionId, user.ikalCompanyId(), accountId, type, points,
                    sourceType.trim(), sourceId.trim(), reason.trim(), auditReference.trim(),
                    dbTime(expiresAt), user.userId());
        } catch (DuplicateKeyException duplicate) {
            return;
        }
        if (points < 0) allocate(accountId, transactionId, -points);
        synchronizeLoyaltySummary(accountId);
    }

    private void allocate(UUID accountId, UUID debitId, long requested) {
        List<CreditLot> credits = jdbc.query("""
                SELECT credit.id,credit.account_id,
                       credit.points-COALESCE(sum(allocation.points),0) remaining
                FROM loyalty_transactions credit
                LEFT JOIN loyalty_point_allocations allocation
                  ON allocation.credit_transaction_id=credit.id
                WHERE credit.account_id=? AND credit.points>0
                  AND (credit.expires_at IS NULL OR credit.expires_at>now())
                GROUP BY credit.id
                HAVING credit.points-COALESCE(sum(allocation.points),0)>0
                ORDER BY credit.expires_at NULLS LAST,credit.occurred_at,credit.id
                """, (rs, row) -> new CreditLot(rs.getObject("id", UUID.class),
                        rs.getObject("account_id", UUID.class), rs.getLong("remaining")),
                accountId);
        long remaining = requested;
        for (CreditLot credit : credits) {
            if (remaining == 0) break;
            long amount = Math.min(remaining, credit.remaining());
            jdbc.update("""
                    INSERT INTO loyalty_point_allocations
                      (debit_transaction_id,credit_transaction_id,points)
                    VALUES (?,?,?)
                    """, debitId, credit.creditId(), amount);
            remaining -= amount;
        }
        if (remaining != 0) throw new IllegalStateException("Loyalty credit allocation failed");
    }

    private void postWallet(UUID customerId, String type, BigDecimal amount,
            String sourceType, String sourceId, String reason, String auditReference,
            CurrentUser user) {
        UUID accountId = walletAccountId(customerId, user.ikalCompanyId());
        jdbc.queryForObject("SELECT id FROM wallet_accounts WHERE id=? FOR UPDATE",
                UUID.class, accountId);
        BigDecimal normalized = MoneyValues.normalize(amount);
        BigDecimal balance = jdbc.queryForObject("""
                SELECT balance FROM wallet_account_balances WHERE account_id=?
                """, BigDecimal.class, accountId);
        if (normalized.signum() == 0) throw new IllegalArgumentException("amount must not be zero");
        if (balance.add(normalized).signum() < 0)
            throw new IllegalStateException("Insufficient wallet balance");
        String currency = jdbc.queryForObject("SELECT currency FROM wallet_accounts WHERE id=?",
                String.class, accountId);
        try {
            jdbc.update("""
                    INSERT INTO wallet_transactions
                      (ikal_company_id,account_id,transaction_type,amount,currency,source_type,
                       source_id,reason,audit_reference,created_by)
                    VALUES (?,?,?,?,?,?,?,?,?,?)
                    """, user.ikalCompanyId(), accountId, type, normalized, currency.trim(),
                    sourceType.trim(), sourceId.trim(), reason.trim(), auditReference.trim(),
                    user.userId());
        } catch (DuplicateKeyException duplicate) {
            return;
        }
    }

    private LoyaltyAccountResponse loyaltyAccount(UUID accountId, UUID customerId, UUID companyId) {
        Balance balance = jdbc.query("""
                SELECT points_balance,lifetime_points_earned,lifetime_points_redeemed
                FROM loyalty_account_balances WHERE account_id=? AND ikal_company_id=?
                """, (rs, row) -> new Balance(rs.getLong(1), rs.getLong(2), rs.getLong(3)),
                accountId, companyId).stream().findFirst()
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("loyalty account"));
        List<TierResponse> tiers = jdbc.query("""
                SELECT * FROM loyalty_tiers WHERE ikal_company_id=? AND status='ACTIVE'
                ORDER BY threshold_points
                """, this::tier, companyId);
        TierResponse current = tiers.stream().filter(value ->
                value.thresholdPoints() <= balance.lifetimeEarned()).reduce((left, right) -> right)
                .orElse(null);
        Long next = tiers.stream().map(TierResponse::thresholdPoints)
                .filter(value -> value > balance.lifetimeEarned()).findFirst().orElse(null);
        List<LoyaltyLedgerEntry> ledger = jdbc.query("""
                SELECT * FROM loyalty_transactions WHERE account_id=?
                ORDER BY occurred_at DESC,id DESC LIMIT 500
                """, this::loyaltyEntry, accountId);
        Long stored = jdbc.queryForObject("""
                SELECT points_balance FROM customer_loyalty_accounts WHERE id=?
                """, Long.class, accountId);
        return new LoyaltyAccountResponse(accountId, customerId, balance.points(),
                balance.lifetimeEarned(), balance.lifetimeRedeemed(), current, next,
                stored != null && stored == balance.points(), List.copyOf(ledger));
    }

    private WalletAccountResponse walletAccount(UUID accountId, UUID customerId, UUID companyId) {
        WalletBalance balance = jdbc.query("""
                SELECT currency,balance FROM wallet_account_balances
                WHERE account_id=? AND ikal_company_id=?
                """, (rs, row) -> new WalletBalance(rs.getString(1).trim(),
                        rs.getBigDecimal(2)), accountId, companyId).stream().findFirst()
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("wallet account"));
        List<WalletLedgerEntry> ledger = jdbc.query("""
                SELECT * FROM wallet_transactions WHERE account_id=?
                ORDER BY occurred_at DESC,id DESC LIMIT 500
                """, this::walletEntry, accountId);
        BigDecimal sum = jdbc.queryForObject("""
                SELECT COALESCE(sum(amount),0) FROM wallet_transactions WHERE account_id=?
                """, BigDecimal.class, accountId);
        return new WalletAccountResponse(accountId, customerId, balance.currency(),
                MoneyValues.normalize(balance.amount()).toPlainString(),
                sum.compareTo(balance.amount()) == 0, List.copyOf(ledger));
    }

    private void synchronizeLoyaltySummary(UUID accountId) {
        jdbc.update("""
                UPDATE customer_loyalty_accounts account SET
                  points_balance=balance.points_balance,
                  lifetime_points_earned=balance.lifetime_points_earned,
                  lifetime_points_redeemed=balance.lifetime_points_redeemed,
                  updated_at=now(),version=account.version+1
                FROM loyalty_account_balances balance
                WHERE account.id=balance.account_id AND account.id=?
                """, accountId);
    }

    private UUID loyaltyAccountId(UUID customerId, UUID companyId) {
        validateCustomer(customerId, companyId);
        jdbc.update("""
                INSERT INTO customer_loyalty_accounts (ikal_company_id,customer_id)
                VALUES (?,?) ON CONFLICT (customer_id) DO NOTHING
                """, companyId, customerId);
        return jdbc.queryForObject("""
                SELECT id FROM customer_loyalty_accounts
                WHERE customer_id=? AND ikal_company_id=?
                """, UUID.class, customerId, companyId);
    }

    private UUID walletAccountId(UUID customerId, UUID companyId) {
        validateCustomer(customerId, companyId);
        String currency = jdbc.queryForObject("""
                SELECT default_currency FROM ikal_companies WHERE id=?
                """, String.class, companyId);
        jdbc.update("""
                INSERT INTO wallet_accounts (ikal_company_id,customer_id,currency)
                VALUES (?,?,?) ON CONFLICT (customer_id,currency) DO NOTHING
                """, companyId, customerId, currency);
        return jdbc.queryForObject("""
                SELECT id FROM wallet_accounts
                WHERE customer_id=? AND ikal_company_id=? AND currency=?
                """, UUID.class, customerId, companyId, currency);
    }

    private void validateCustomer(UUID customerId, UUID companyId) {
        Integer count = jdbc.queryForObject("""
                SELECT count(*) FROM customers WHERE id=? AND ikal_company_id=?
                  AND status='ACTIVE' AND deleted_at IS NULL
                """, Integer.class, customerId, companyId);
        if (count == null || count == 0)
            throw NotFoundOrAccessDeniedException.forResource("customer");
    }

    private void insertRule(UUID id, RuleWriteRequest request, int ruleVersion,
            CurrentUser user) {
        jdbc.update("""
                INSERT INTO loyalty_rules
                  (id,ikal_company_id,brand_id,sales_channel_id,code,rule_version,
                   name_en,name_ar,rule_type,points_per_sar,sar_per_point,minimum_points,
                   expiry_days,scope_type,scope_id,valid_from,valid_to,created_by,updated_by)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """, id, user.ikalCompanyId(), request.brandId(), request.salesChannelId(),
                code(request.code()), ruleVersion, request.nameEn().trim(), request.nameAr().trim(),
                request.ruleType(), request.pointsPerSar(), request.sarPerPoint(),
                defaultLong(request.minimumPoints()), request.expiryDays(), request.scopeType(),
                request.scopeId(), dbTime(request.validFrom()), dbTime(request.validTo()),
                user.userId(), user.userId());
    }

    private RuleResponse findRule(UUID id, UUID companyId) {
        return jdbc.query("SELECT * FROM loyalty_rules WHERE id=? AND ikal_company_id=?",
                this::rule, id, companyId).stream().findFirst()
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("loyalty rule"));
    }

    private TierResponse findTier(UUID id, UUID companyId) {
        return jdbc.query("SELECT * FROM loyalty_tiers WHERE id=? AND ikal_company_id=?",
                this::tier, id, companyId).stream().findFirst()
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("loyalty tier"));
    }

    private RuleResponse rule(ResultSet rs, int row) throws SQLException {
        return new RuleResponse(rs.getObject("id", UUID.class), rs.getObject("brand_id", UUID.class),
                rs.getObject("sales_channel_id", UUID.class), rs.getString("code"),
                rs.getInt("rule_version"), rs.getString("name_en"), rs.getString("name_ar"),
                rs.getString("rule_type"), decimal(rs, "points_per_sar"),
                decimal(rs, "sar_per_point"), rs.getLong("minimum_points"),
                (Integer) rs.getObject("expiry_days"), rs.getString("scope_type"),
                rs.getObject("scope_id", UUID.class), instant(rs, "valid_from"),
                instant(rs, "valid_to"), rs.getString("status"), rs.getLong("version"));
    }

    private TierResponse tier(ResultSet rs, int row) throws SQLException {
        return new TierResponse(rs.getObject("id", UUID.class), rs.getString("code"),
                rs.getString("name_en"), rs.getString("name_ar"),
                rs.getLong("threshold_points"), readJson(rs.getString("benefits")),
                rs.getString("status"), rs.getLong("version"));
    }

    private LoyaltyLedgerEntry loyaltyEntry(ResultSet rs, int row) throws SQLException {
        return new LoyaltyLedgerEntry(rs.getObject("id", UUID.class),
                rs.getString("transaction_type"), rs.getLong("points"),
                rs.getString("source_type"), rs.getString("source_id"), rs.getString("reason"),
                rs.getString("audit_reference"), instant(rs, "expires_at"),
                instant(rs, "occurred_at"));
    }

    private WalletLedgerEntry walletEntry(ResultSet rs, int row) throws SQLException {
        return new WalletLedgerEntry(rs.getObject("id", UUID.class),
                rs.getString("transaction_type"), decimal(rs, "amount"),
                rs.getString("currency").trim(), rs.getString("source_type"),
                rs.getString("source_id"), rs.getString("reason"),
                rs.getString("audit_reference"), instant(rs, "occurred_at"));
    }

    private static void validateRule(RuleWriteRequest request) {
        if (request.validTo() != null && !request.validTo().isAfter(request.validFrom()))
            throw new IllegalArgumentException("validTo must be after validFrom");
        if ("EARN".equals(request.ruleType()) && positive(request.pointsPerSar())
                || "REDEEM".equals(request.ruleType()) && positive(request.sarPerPoint())
                || "EXPIRY".equals(request.ruleType()) && request.expiryDays() != null
                    && request.expiryDays() > 0) {
            // valid type-specific value
        } else throw new IllegalArgumentException("Rule value does not match ruleType");
        if ("IKAL_COMPANY".equals(request.scopeType()) != (request.scopeId() == null))
            throw new IllegalArgumentException("scopeId does not match scopeType");
        if ("BRAND".equals(request.scopeType()) && !request.scopeId().equals(request.brandId()))
            throw new IllegalArgumentException("brand scope does not match brandId");
        if ("SALES_CHANNEL".equals(request.scopeType())
                && !request.scopeId().equals(request.salesChannelId()))
            throw new IllegalArgumentException("sales-channel scope does not match salesChannelId");
    }

    private static boolean positive(BigDecimal value) {
        return value != null && value.signum() > 0;
    }

    private static void validateBenefits(JsonNode benefits) {
        if (benefits == null || !benefits.isObject())
            throw new IllegalArgumentException("benefits must be a JSON object");
        benefits.fieldNames().forEachRemaining(key -> {
            if (!TIER_BENEFIT_KEYS.contains(key))
                throw new IllegalArgumentException("Unsupported tier benefit: " + key);
        });
        validateDecimalBenefit(benefits, "pointsMultiplier", BigDecimal.ONE, BigDecimal.TEN);
        validateDecimalBenefit(benefits, "orderDiscountPercent", BigDecimal.ZERO,
                BigDecimal.valueOf(100));
        validateIntegerBenefit(benefits, "birthdayBonusPoints", 0, 1_000_000);
        validateBooleanBenefit(benefits, "freeDelivery");
        validateBooleanBenefit(benefits, "exclusiveOffers");
        validateBooleanBenefit(benefits, "prioritySupport");
        validateTextBenefit(benefits, "descriptionEn");
        validateTextBenefit(benefits, "descriptionAr");
    }

    private static void validateDecimalBenefit(JsonNode benefits, String key,
            BigDecimal minimum, BigDecimal maximum) {
        JsonNode value = benefits.get(key);
        if (value == null) return;
        if (!value.isNumber() || value.decimalValue().compareTo(minimum) < 0
                || value.decimalValue().compareTo(maximum) > 0)
            throw new IllegalArgumentException(
                    key + " must be between " + minimum + " and " + maximum);
    }

    private static void validateIntegerBenefit(JsonNode benefits, String key,
            long minimum, long maximum) {
        JsonNode value = benefits.get(key);
        if (value == null) return;
        if (!value.isIntegralNumber() || !value.canConvertToLong()
                || value.longValue() < minimum || value.longValue() > maximum)
            throw new IllegalArgumentException(
                    key + " must be an integer between " + minimum + " and " + maximum);
    }

    private static void validateBooleanBenefit(JsonNode benefits, String key) {
        JsonNode value = benefits.get(key);
        if (value != null && !value.isBoolean())
            throw new IllegalArgumentException(key + " must be a boolean");
    }

    private static void validateTextBenefit(JsonNode benefits, String key) {
        JsonNode value = benefits.get(key);
        if (value != null && (!value.isTextual() || value.textValue().isBlank()
                || value.textValue().length() > 255))
            throw new IllegalArgumentException(
                    key + " must be non-blank text of at most 255 characters");
    }

    private void require(CurrentUser user, String... accepted) {
        for (String permission : accepted) {
            if (permissions.hasPermission(user, permission,
                    RequiredScope.ikalCompany(user.ikalCompanyId()))) return;
        }
        permissions.require(user, accepted[0],
                RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    private void record(CurrentUser user, String action, UUID id) {
        audit.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(),
                action, "LOYALTY_WALLET", id));
    }

    private String writeJson(JsonNode value) {
        try { return json.writeValueAsString(value); }
        catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Invalid benefits JSON", exception);
        }
    }

    private JsonNode readJson(String value) {
        try { return json.readTree(value); }
        catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored benefits JSON is invalid", exception);
        }
    }

    private static String code(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String maskPhone(String value) {
        if (value == null || value.length() < 4) return "****";
        return "*".repeat(Math.max(4, value.length() - 4))
                + value.substring(value.length() - 4);
    }

    private static long defaultLong(Long value) { return value == null ? 0 : value; }
    private static String decimal(ResultSet rs, String column) throws SQLException {
        BigDecimal value = rs.getBigDecimal(column);
        return value == null ? null : value.toPlainString();
    }
    private static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }
    private static OffsetDateTime dbTime(Instant value) {
        return value == null ? null : OffsetDateTime.ofInstant(value, ZoneOffset.UTC);
    }

    private record Balance(long points, long lifetimeEarned, long lifetimeRedeemed) {}
    private record WalletBalance(String currency, BigDecimal amount) {}
    private record CreditLot(UUID creditId, UUID accountId, long remaining) {}
}
