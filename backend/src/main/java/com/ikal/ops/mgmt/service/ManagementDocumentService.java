package com.ikal.ops.mgmt.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.mgmt.dto.ManagementDocumentResponse;
import com.ikal.ops.mgmt.dto.ManagementDocumentWriteRequest;
import com.ikal.ops.mgmt.event.PromotionPublished;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Compatibility API over dedicated family tables; management_documents is history only. */
@Service
public class ManagementDocumentService {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Map<String, String> DOMAIN_TABLES = Map.ofEntries(
            Map.entry("PROMOTION", "promotions"),
            Map.entry("COUPON", "coupons"),
            Map.entry("COUPON_REDEMPTION", "coupon_redemptions"),
            Map.entry("LOYALTY_RULE", "loyalty_rules"),
            Map.entry("LOYALTY_TIER", "loyalty_tiers"),
            Map.entry("LOYALTY_ADJUSTMENT", "loyalty_transactions"),
            Map.entry("WALLET_ACCOUNT", "wallet_accounts"),
            Map.entry("WALLET_ADJUSTMENT", "wallet_transactions"),
            Map.entry("ATTENDANCE_SHIFT", "attendance_shifts"),
            Map.entry("ATTENDANCE_RECORD", "attendance_records"),
            Map.entry("ATTENDANCE_CORRECTION", "attendance_corrections"),
            Map.entry("APPLICATION_NOTE", "recruitment_application_notes"));
    private static final Map<String, Set<String>> READ_PERMISSIONS = Map.ofEntries(
            Map.entry("PROMOTION", Set.of("promotion.read", "promotion.manage", "marketing.campaign.read")),
            Map.entry("COUPON", Set.of("promotion.read", "promotion.manage")),
            Map.entry("COUPON_REDEMPTION", Set.of("promotion.read", "promotion.manage")),
            Map.entry("LOYALTY_RULE", Set.of("loyalty.manage", "loyalty.account.read")),
            Map.entry("LOYALTY_TIER", Set.of("loyalty.manage", "loyalty.account.read")),
            Map.entry("LOYALTY_ADJUSTMENT", Set.of("loyalty.manage", "loyalty.points.adjust", "wallet.adjust")),
            Map.entry("WALLET_ACCOUNT", Set.of("loyalty.manage", "wallet.adjust", "loyalty.account.read")),
            Map.entry("WALLET_ADJUSTMENT", Set.of("wallet.adjust", "loyalty.manage")),
            Map.entry("INVENTORY_ITEM", Set.of("inventory.manage", "inventory.item.read")),
            Map.entry("INVENTORY_LOCATION", Set.of("inventory.manage", "inventory.location.read")),
            Map.entry("INVENTORY_MOVEMENT", Set.of("inventory.manage", "inventory.stock_movement.read")),
            Map.entry("INVENTORY_COUNT", Set.of("inventory.manage")),
            Map.entry("SALARY_PROFILE", Set.of("payroll.manage", "payroll.salary_profile.manage")),
            Map.entry("PAYROLL_RUN", Set.of("payroll.manage", "payroll.run.read")),
            Map.entry("PAYROLL_ADVANCE", Set.of("payroll.manage", "payroll.advance.read")),
            Map.entry("ATTENDANCE_SHIFT", Set.of("hr.attendance.manage", "attendance.log.read")),
            Map.entry("ATTENDANCE_RECORD", Set.of("hr.attendance.manage", "attendance.log.read")),
            Map.entry("ATTENDANCE_CORRECTION", Set.of("hr.attendance.manage", "attendance.log.adjust")),
            Map.entry("ONBOARDING", Set.of("hr.employee.manage")),
            Map.entry("TERMINATION", Set.of("hr.employee.manage")),
            Map.entry("HR_REQUEST_MESSAGE", Set.of("hr.request.read", "hr.request.manage")),
            Map.entry("REPORT_RUN", Set.of("analytics.read", "analytics.kpi.read")),
            Map.entry("REPORT_EXPORT", Set.of("analytics.read", "analytics.kpi.read")),
            Map.entry("PRODUCT", Set.of("product.manage", "product.read")),
            Map.entry("APPLICATION_NOTE", Set.of("recruitment.manage", "recruitment.application.read")),
            Map.entry("APPLICATION_INTERVIEW", Set.of("recruitment.manage", "recruitment.application.read")),
            Map.entry("JOB_QUESTION", Set.of("recruitment.manage"))
    );
    private static final Map<String, Set<String>> WRITE_PERMISSIONS = Map.ofEntries(
            Map.entry("PROMOTION", Set.of("promotion.manage", "marketing.campaign.manage")),
            Map.entry("COUPON", Set.of("promotion.manage")),
            Map.entry("COUPON_REDEMPTION", Set.of("promotion.manage")),
            Map.entry("LOYALTY_RULE", Set.of("loyalty.manage")),
            Map.entry("LOYALTY_TIER", Set.of("loyalty.manage")),
            Map.entry("LOYALTY_ADJUSTMENT", Set.of("loyalty.manage", "loyalty.points.adjust", "wallet.adjust")),
            Map.entry("WALLET_ACCOUNT", Set.of("wallet.adjust", "loyalty.manage")),
            Map.entry("WALLET_ADJUSTMENT", Set.of("wallet.adjust", "loyalty.manage")),
            Map.entry("INVENTORY_ITEM", Set.of("inventory.manage", "inventory.item.manage")),
            Map.entry("INVENTORY_LOCATION", Set.of("inventory.manage", "inventory.location.manage")),
            Map.entry("INVENTORY_MOVEMENT", Set.of("inventory.manage", "inventory.stock.adjust")),
            Map.entry("INVENTORY_COUNT", Set.of("inventory.manage")),
            Map.entry("SALARY_PROFILE", Set.of("payroll.manage", "payroll.salary_profile.manage")),
            Map.entry("PAYROLL_RUN", Set.of("payroll.manage", "payroll.approve", "payroll.run.approve")),
            Map.entry("PAYROLL_ADVANCE", Set.of("payroll.manage", "payroll.approve", "payroll.advance.approve")),
            Map.entry("ATTENDANCE_SHIFT", Set.of("hr.attendance.manage")),
            Map.entry("ATTENDANCE_RECORD", Set.of("hr.attendance.manage")),
            Map.entry("ATTENDANCE_CORRECTION", Set.of("hr.attendance.manage")),
            Map.entry("ONBOARDING", Set.of("hr.employee.manage")),
            Map.entry("TERMINATION", Set.of("hr.employee.manage")),
            Map.entry("HR_REQUEST_MESSAGE", Set.of("hr.request.manage")),
            Map.entry("REPORT_RUN", Set.of("analytics.read", "analytics.kpi.read")),
            Map.entry("REPORT_EXPORT", Set.of("analytics.read", "analytics.kpi.read")),
            Map.entry("PRODUCT", Set.of("product.manage")),
            Map.entry("APPLICATION_NOTE", Set.of("recruitment.manage")),
            Map.entry("APPLICATION_INTERVIEW", Set.of("recruitment.manage")),
            Map.entry("JOB_QUESTION", Set.of("recruitment.manage"))
    );

    private final JdbcTemplate jdbc;
    private final PermissionService permissions;
    private final AuditService audit;
    private final PromotionPublishedHook promotionPublishedHook;

    public ManagementDocumentService(
            JdbcTemplate jdbc, PermissionService permissions, AuditService audit) {
        this(jdbc, permissions, audit, PromotionPublishedHook.NONE);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public ManagementDocumentService(
            JdbcTemplate jdbc, PermissionService permissions, AuditService audit,
            PromotionPublishedHook promotionPublishedHook) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.permissions = Objects.requireNonNull(permissions);
        this.audit = Objects.requireNonNull(audit);
        this.promotionPublishedHook = Objects.requireNonNull(promotionPublishedHook);
    }

    @Transactional(readOnly = true)
    public List<ManagementDocumentResponse> list(String family, String status, CurrentUser user) {
        requireAny(user, readPermissions(family), user.ikalCompanyId());
        if (status == null || status.isBlank()) {
            return jdbc.query(
                    """
                    SELECT * FROM %s
                    WHERE ikal_company_id = ? AND family = ? AND deleted_at IS NULL
                    ORDER BY updated_at DESC
                    """.formatted(tableFor(family)),
                    this::mapRow,
                    user.ikalCompanyId(),
                    family);
        }
        return jdbc.query(
                """
                SELECT * FROM %s
                WHERE ikal_company_id = ? AND family = ? AND status = ? AND deleted_at IS NULL
                ORDER BY updated_at DESC
                """.formatted(tableFor(family)),
                this::mapRow,
                user.ikalCompanyId(),
                family,
                status);
    }

    @Transactional(readOnly = true)
    public List<ManagementDocumentResponse> listByParent(
            String family, UUID parentId, CurrentUser user) {
        requireAny(user, readPermissions(family), user.ikalCompanyId());
        return jdbc.query(
                """
                SELECT * FROM %s
                WHERE ikal_company_id = ? AND family = ? AND parent_id = ? AND deleted_at IS NULL
                ORDER BY updated_at DESC
                """.formatted(tableFor(family)),
                this::mapRow,
                user.ikalCompanyId(),
                family,
                parentId);
    }

    @Transactional(readOnly = true)
    public List<ManagementDocumentResponse> listByEmployee(
            String family, UUID employeeId, CurrentUser user) {
        requireAny(user, readPermissions(family), user.ikalCompanyId());
        return listByEmployeeAfterExactScopeAuthorization(family, employeeId, user);
    }

    /** Caller must first apply an employee exact-scope permission guard. */
    @Transactional(readOnly = true)
    public List<ManagementDocumentResponse> listByEmployeeAfterExactScopeAuthorization(
            String family, UUID employeeId, CurrentUser user) {
        return jdbc.query(
                """
                SELECT * FROM %s
                WHERE ikal_company_id = ? AND family = ? AND employee_id = ? AND deleted_at IS NULL
                ORDER BY updated_at DESC
                """.formatted(tableFor(family)),
                this::mapRow,
                user.ikalCompanyId(),
                family,
                employeeId);
    }

    @Transactional(readOnly = true)
    public ManagementDocumentResponse get(UUID id, String family, CurrentUser user) {
        requireAny(user, readPermissions(family), user.ikalCompanyId());
        List<ManagementDocumentResponse> rows = jdbc.query(
                """
                SELECT * FROM %s
                WHERE id = ? AND ikal_company_id = ? AND family = ? AND deleted_at IS NULL
                """.formatted(tableFor(family)),
                this::mapRow,
                id,
                user.ikalCompanyId(),
                family);
        if (rows.isEmpty()) {
            throw NotFoundOrAccessDeniedException.forResource(family.toLowerCase(Locale.ROOT));
        }
        return rows.getFirst();
    }

    @Transactional
    public ManagementDocumentResponse create(
            String family, ManagementDocumentWriteRequest request, CurrentUser user) {
        requireAny(user, writePermissions(family), user.ikalCompanyId());
        UUID id = UUID.randomUUID();
        String status = firstNonBlank(request.status(), defaultCreateStatus(family));
        jdbc.update(
                """
                INSERT INTO %s (
                    id, ikal_company_id, legal_entity_id, brand_id, outlet_id, kitchen_id,
                    family, document_type, code, name_en, name_ar, status, customer_id,
                    employee_id, order_id, parent_id, quantity, unit_price, amount, tax_amount,
                    total_amount, currency, rate, notes, attributes, issued_at, created_by, updated_by
                ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?::jsonb,?,?,?)
                """.formatted(tableFor(family)),
                id,
                user.ikalCompanyId(),
                request.legalEntityId(),
                request.brandId(),
                request.outletId(),
                request.kitchenId(),
                family,
                firstNonBlank(request.documentType(), family),
                optional(request.code()),
                request.nameEn().trim(),
                request.nameAr().trim(),
                status,
                request.customerId(),
                request.employeeId(),
                request.orderId(),
                request.parentId(),
                decimal(request.quantity()),
                decimal(request.unitPrice()),
                decimal(request.amount()),
                decimal(request.taxAmount()),
                decimal(request.totalAmount()),
                firstNonBlank(request.currency(), "SAR"),
                decimal(request.rate()),
                optional(request.notes()),
                attributesJson(request.attributes()),
                Instant.now(),
                user.userId(),
                user.userId());
        audit.record(AuditCommand.of(
                user.ikalCompanyId(), request.legalEntityId(), user.userId(),
                family.toLowerCase(Locale.ROOT) + ".created", family, id));
        return get(id, family, user);
    }

    @Transactional
    public ManagementDocumentResponse update(
            UUID id, String family, ManagementDocumentWriteRequest request, CurrentUser user) {
        requireAny(user, writePermissions(family), user.ikalCompanyId());
        ManagementDocumentResponse current = get(id, family, user);
        int updated = jdbc.update(
                """
                UPDATE %s SET
                    legal_entity_id = ?, brand_id = ?, outlet_id = ?, kitchen_id = ?,
                    document_type = ?, code = ?, name_en = ?, name_ar = ?, status = ?,
                    customer_id = ?, employee_id = ?, order_id = ?, parent_id = ?,
                    quantity = ?, unit_price = ?, amount = ?, tax_amount = ?, total_amount = ?,
                    currency = ?, rate = ?, notes = ?, attributes = ?::jsonb,
                    updated_at = now(), updated_by = ?, version = version + 1
                WHERE id = ? AND ikal_company_id = ? AND family = ? AND deleted_at IS NULL
                """.formatted(tableFor(family)),
                firstUuid(request.legalEntityId(), current.legalEntityId()),
                firstUuid(request.brandId(), current.brandId()),
                firstUuid(request.outletId(), current.outletId()),
                firstUuid(request.kitchenId(), current.kitchenId()),
                firstNonBlank(request.documentType(), current.documentType()),
                firstNonBlank(request.code(), current.code()),
                firstNonBlank(request.nameEn(), current.nameEn()),
                firstNonBlank(request.nameAr(), current.nameAr()),
                firstNonBlank(request.status(), current.status()),
                firstUuid(request.customerId(), current.customerId()),
                firstUuid(request.employeeId(), current.employeeId()),
                firstUuid(request.orderId(), current.orderId()),
                firstUuid(request.parentId(), current.parentId()),
                decimal(firstNonBlank(request.quantity(), current.quantity())),
                decimal(firstNonBlank(request.unitPrice(), current.unitPrice())),
                decimal(firstNonBlank(request.amount(), current.amount())),
                decimal(firstNonBlank(request.taxAmount(), current.taxAmount())),
                decimal(firstNonBlank(request.totalAmount(), current.totalAmount())),
                firstNonBlank(request.currency(), current.currency()),
                decimal(firstNonBlank(request.rate(), current.rate())),
                firstNonBlank(request.notes(), current.notes()),
                attributesJson(request.attributes() == null ? current.attributes() : request.attributes()),
                user.userId(),
                id,
                user.ikalCompanyId(),
                family);
        if (updated == 0) {
            throw NotFoundOrAccessDeniedException.forResource(family.toLowerCase(Locale.ROOT));
        }
        audit.record(AuditCommand.of(
                user.ikalCompanyId(), current.legalEntityId(), user.userId(),
                family.toLowerCase(Locale.ROOT) + ".updated", family, id));
        return get(id, family, user);
    }

    @Transactional
    public ManagementDocumentResponse transition(
            UUID id, String family, String action, String reason, CurrentUser user) {
        requireAny(user, writePermissions(family), user.ikalCompanyId());
        ManagementDocumentResponse current = get(id, family, user);
        String next = nextStatus(family, current.status(), action, reason);
        jdbc.update(
                """
                UPDATE %s
                SET status = ?, notes = COALESCE(?, notes), updated_at = now(),
                    updated_by = ?, version = version + 1
                WHERE id = ? AND ikal_company_id = ? AND deleted_at IS NULL
                """.formatted(tableFor(family)),
                next,
                optional(reason),
                user.userId(),
                id,
                user.ikalCompanyId());
        audit.record(AuditCommand.of(
                user.ikalCompanyId(), current.legalEntityId(), user.userId(),
                family.toLowerCase(Locale.ROOT) + "." + action.toLowerCase(Locale.ROOT), family, id));
        if ("PROMOTION".equals(family) && !"PUBLISHED".equals(current.status())
                && "PUBLISHED".equals(next)) {
            promotionPublishedHook.onPublished(new PromotionPublished(
                    user.ikalCompanyId(), id, current.brandId(), current.nameEn(),
                    current.nameAr(), user.userId()));
        }
        return get(id, family, user);
    }

    private void requireAny(CurrentUser user, Set<String> codes, UUID companyId) {
        Objects.requireNonNull(user, "user is required");
        RequiredScope scope = RequiredScope.ikalCompany(companyId);
        for (String code : codes) {
            if (permissions.hasPermission(user, code, scope)) {
                permissions.require(user, code, scope);
                return;
            }
        }
        permissions.require(user, codes.iterator().next(), scope);
    }

    private Set<String> readPermissions(String family) {
        return READ_PERMISSIONS.getOrDefault(family, Set.of("system.admin"));
    }

    private Set<String> writePermissions(String family) {
        return WRITE_PERMISSIONS.getOrDefault(family, Set.of("system.admin"));
    }

    private static String tableFor(String family) {
        String table = DOMAIN_TABLES.get(family);
        if (table == null) {
            throw new IllegalStateException(
                    "No dedicated domain table is registered for active family " + family);
        }
        return table;
    }

    private static String defaultCreateStatus(String family) {
        return switch (family) {
            case "PROMOTION", "COUPON",
                    "PAYROLL_RUN", "ONBOARDING", "TERMINATION", "REPORT_RUN" -> "DRAFT";
            default -> "ACTIVE";
        };
    }

    private static String nextStatus(String family, String current, String action, String reason) {
        String normalized = action.toLowerCase(Locale.ROOT).replace('_', '-');
        return switch (normalized) {
            case "publish", "activate" -> "ACTIVE".equals(current) || "PUBLISHED".equals(current)
                    ? current : ("PROMOTION".equals(family) || "COUPON".equals(family) ? "PUBLISHED" : "ACTIVE");
            case "deactivate", "archive", "close" -> "INACTIVE";
            case "submit" -> "SUBMITTED";
            case "approve" -> "APPROVED";
            case "reject" -> requireReason(reason, "REJECTED");
            case "post", "finalize", "complete", "execute" -> "POSTED";
            case "cancel" -> requireReason(reason, "CANCELLED");
            case "assign", "picked-up", "out-for-delivery" -> normalized.toUpperCase(Locale.ROOT);
            case "delivered" -> "DELIVERED";
            case "failed" -> requireReason(reason, "FAILED");
            case "retry" -> "PENDING";
            case "dead-letter" -> "DEAD_LETTER";
            default -> throw new IllegalArgumentException("Unsupported action: " + action);
        };
    }

    private static String requireReason(String reason, String status) {
        if (!StringUtils.hasText(reason)) {
            throw new IllegalArgumentException("reason is required");
        }
        return status;
    }

    private ManagementDocumentResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new ManagementDocumentResponse(
                uuid(rs, "id"),
                uuid(rs, "ikal_company_id"),
                uuid(rs, "legal_entity_id"),
                uuid(rs, "brand_id"),
                uuid(rs, "outlet_id"),
                uuid(rs, "kitchen_id"),
                rs.getString("family"),
                rs.getString("document_type"),
                rs.getString("code"),
                rs.getString("name_en"),
                rs.getString("name_ar"),
                rs.getString("status"),
                uuid(rs, "customer_id"),
                uuid(rs, "employee_id"),
                uuid(rs, "order_id"),
                uuid(rs, "parent_id"),
                ManagementDocumentResponse.money(rs.getBigDecimal("quantity")),
                ManagementDocumentResponse.money(rs.getBigDecimal("unit_price")),
                ManagementDocumentResponse.money(rs.getBigDecimal("amount")),
                ManagementDocumentResponse.money(rs.getBigDecimal("tax_amount")),
                ManagementDocumentResponse.money(rs.getBigDecimal("total_amount")),
                rs.getString("currency"),
                ManagementDocumentResponse.money(rs.getBigDecimal("rate")),
                rs.getString("notes"),
                readJson(rs.getString("attributes")),
                timestamp(rs, "issued_at"),
                timestamp(rs, "created_at"),
                timestamp(rs, "updated_at"),
                rs.getLong("version"));
    }

    private static JsonNode readJson(String value) {
        try {
            return OBJECT_MAPPER.readTree(value == null || value.isBlank() ? "{}" : value);
        } catch (Exception ex) {
            return OBJECT_MAPPER.createObjectNode();
        }
    }

    private static String attributesJson(JsonNode node) {
        return node == null || node.isNull() ? "{}" : node.toString();
    }

    private static UUID uuid(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, UUID.class);
    }

    private static Instant timestamp(ResultSet rs, String column) throws SQLException {
        var value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    private static BigDecimal decimal(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return new BigDecimal(value.trim());
    }

    private static String optional(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String firstNonBlank(String preferred, String fallback) {
        return StringUtils.hasText(preferred) ? preferred.trim() : fallback;
    }

    private static UUID firstUuid(UUID preferred, UUID fallback) {
        return preferred == null ? fallback : preferred;
    }
}
