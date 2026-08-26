package com.ikal.ops.analytics.service;

import static com.ikal.ops.analytics.dto.ReportDtos.*;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportQueryService {
    private static final ZoneId RIYADH = ZoneId.of("Asia/Riyadh");
    private static final int MAX_EXPORT_ROWS = 100;
    private static final List<ParameterDefinition> DATE_PARAMETERS = List.of(
            new ParameterDefinition("dateFrom", "DATE", false, "Date from", "من تاريخ", List.of()),
            new ParameterDefinition("dateTo", "DATE", false, "Date to", "إلى تاريخ", List.of()));

    private static final Map<String, Spec> SPECS = Map.ofEntries(
            Map.entry("orders", new Spec("commercial", "orders.order.read",
                    List.of("IKAL_COMPANY", "LEGAL_ENTITY", "BRAND", "OUTLET", "KITCHEN"),
                    "/orders", "status", "Orders", "الطلبات")),
            Map.entry("complaints", new Spec("operational", "complaint.read",
                    List.of("IKAL_COMPANY", "BRAND"), "/complaints", "status", "Complaints", "الشكاوى")),
            Map.entry("recruitment", new Spec("hr", "recruitment.application.read",
                    List.of("IKAL_COMPANY"), "/recruitment/applications", "status", "Applications", "طلبات التوظيف")),
            Map.entry("hr", new Spec("hr", "hr.employee.read",
                    List.of("IKAL_COMPANY", "LEGAL_ENTITY", "BRAND"), "/hr/employees", "status", "Employees", "الموظفون")),
            Map.entry("security", new Spec("operational", "audit.security.read",
                    List.of("IKAL_COMPANY"), "/audit/security-events", "risk", "Security events", "أحداث الأمان")),
            Map.entry("inventory", new Spec("inventory", "inventory.read",
                    List.of("IKAL_COMPANY", "OUTLET", "KITCHEN"), "/inventory", "movementType", "Movements", "الحركات")),
            Map.entry("finance", new Spec("finance", "accounting.read",
                    List.of("IKAL_COMPANY", "LEGAL_ENTITY"), "/finance/accounting", "status", "Journals", "القيود")));

    private final JdbcTemplate jdbc;
    private final PermissionService permissions;
    private final Clock clock;
    private final AuditService audit;

    public ReportQueryService(JdbcTemplate jdbc, PermissionService permissions, Clock clock, AuditService audit) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.permissions = Objects.requireNonNull(permissions);
        this.clock = Objects.requireNonNull(clock);
        this.audit = Objects.requireNonNull(audit);
    }

    @Transactional(readOnly = true)
    public List<ReportDefinitionResponse> definitions(
            CurrentUser user, UUID legalEntityId, UUID brandId, UUID outletId, UUID kitchenId) {
        RequiredScope scope = scope(user, legalEntityId, brandId, outletId, kitchenId);
        String scopeType = scope.type().name();
        return jdbc.query("SELECT code, name_en, name_ar FROM report_definitions ORDER BY code", (rs, row) -> {
                    Spec spec = SPECS.get(rs.getString("code"));
                    if (spec == null || !spec.scopeTypes().contains(scopeType)
                            || !permissions.hasPermission(user, "analytics.read", scope)
                            || !permissions.hasPermission(user, spec.permission(), scope)) return null;
                    return definition(rs.getString("code"), rs.getString("name_en"), rs.getString("name_ar"), spec);
                }).stream()
                .filter(Objects::nonNull)
                .toList();
    }

    @Transactional
    public ReportResultResponse run(String code, ReportRunRequest request, CurrentUser user) {
        Spec spec = requireSpec(code);
        RequiredScope requiredScope = scope(user, request.legalEntityId(), request.brandId(),
                request.outletId(), request.kitchenId());
        if (!spec.scopeTypes().contains(requiredScope.type().name())) {
            throw new IllegalArgumentException("report does not accept the selected scope type");
        }
        permissions.require(user, "analytics.read", requiredScope);
        permissions.require(user, spec.permission(), requiredScope);

        LocalDate to = request.dateTo() == null ? LocalDate.now(clock.withZone(RIYADH)) : request.dateTo();
        LocalDate from = request.dateFrom() == null ? to.minusDays(29) : request.dateFrom();
        if (from.isAfter(to) || from.plusYears(1).isBefore(to)) {
            throw new IllegalArgumentException("report date range is invalid");
        }
        Query query = query(code, request, user.ikalCompanyId(), from, to);
        List<Map<String, Object>> raw = jdbc.queryForList(query.sql(), query.args().toArray());
        List<Map<String, String>> rows = raw.stream().limit(request.limit()).map(this::stringRow).toList();
        long total = raw.stream().mapToLong(row -> ((Number) row.get("record_count")).longValue()).sum();
        BigDecimal amount = raw.stream().map(row -> decimal(row.get("amount")))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<ReportMetric> cards = new ArrayList<>();
        cards.add(new ReportMetric("recordCount", spec.metricEn(), spec.metricAr(),
                Long.toString(total), "INTEGER", null));
        List<String> currencies = raw.stream().map(row -> Objects.toString(row.get("currency"), ""))
                .filter(value -> !value.isBlank()).distinct().toList();
        if (query.money() && currencies.size() == 1) {
            cards.add(new ReportMetric("amount", "Total amount", "إجمالي المبلغ",
                    amount.toPlainString(), "MONEY", currencies.getFirst()));
        }
        List<ReportSeriesPoint> points = rows.stream()
                .map(row -> new ReportSeriesPoint(row.get("dimension"), row.get("record_count"))).toList();
        audit.recordSensitiveRead("report_result_" + code, null);
        return new ReportResultResponse(code, spec.category(), Instant.now(clock), from, to,
                scopeMap(request), List.copyOf(cards),
                List.of(new ReportSeries("countByDimension", spec.metricEn(), spec.metricAr(), points)),
                new ReportTable(List.of("dimension", "record_count", "aggregate_value", "currency"), rows,
                        raw.size(), raw.size() > rows.size()),
                List.of(new ReportDrillDown("Open source records", "فتح السجلات المصدرية", spec.drillDown())));
    }

    public int maximumExportRows(String code) { return requireSpec(code).maximumExportRows(); }

    public RequiredScope requiredScope(ReportRunRequest request, CurrentUser user) {
        return scope(user, request.legalEntityId(), request.brandId(), request.outletId(), request.kitchenId());
    }

    private Query query(String code, ReportRunRequest request, UUID companyId, LocalDate from, LocalDate to) {
        List<Object> args = new ArrayList<>();
        args.add(companyId);
        args.add(Timestamp.from(from.atStartOfDay(RIYADH).toInstant()));
        args.add(Timestamp.from(to.plusDays(1).atStartOfDay(RIYADH).toInstant()));
        return switch (code) {
            case "orders" -> scoped("""
                    SELECT (o.status || ':' || o.currency) AS dimension, count(*) AS record_count,
                           COALESCE(sum(o.grand_total), 0) AS amount, o.currency
                    FROM orders o WHERE o.ikal_company_id = ? AND o.deleted_at IS NULL
                      AND o.created_at >= ? AND o.created_at < ?
                    """, "o", request, args, true);
            case "complaints" -> scoped("""
                    SELECT c.status AS dimension, count(*) AS record_count, 0::numeric AS amount, NULL::varchar AS currency
                    FROM complaints c JOIN brands b ON b.id = c.brand_id
                    WHERE b.ikal_company_id = ? AND c.deleted_at IS NULL
                      AND c.created_at >= ? AND c.created_at < ?
                    """, "c", request, args, false);
            case "recruitment" -> grouped("""
                    SELECT a.status AS dimension, count(*) AS record_count, 0::numeric AS amount, NULL::varchar AS currency
                    FROM job_applications a WHERE a.ikal_company_id = ? AND a.deleted_at IS NULL
                      AND a.created_at >= ? AND a.created_at < ?
                    """, args, false);
            case "hr" -> scoped("""
                    SELECT e.status AS dimension, count(*) AS record_count, 0::numeric AS amount, NULL::varchar AS currency
                    FROM employees e WHERE e.ikal_company_id = ? AND e.deleted_at IS NULL
                      AND e.created_at >= ? AND e.created_at < ?
                    """, "e", request, args, false);
            case "security" -> grouped("""
                    SELECT s.risk_level AS dimension, count(*) AS record_count, 0::numeric AS amount, NULL::varchar AS currency
                    FROM security_events s WHERE s.ikal_company_id = ?
                      AND s.created_at >= ? AND s.created_at < ?
                    """, args, false);
            case "inventory" -> inventoryQuery(request, args);
            case "finance" -> scoped("""
                    SELECT (j.status || ':' || j.currency) AS dimension, count(*) AS record_count,
                           COALESCE(sum(j.total_debit), 0) AS amount, j.currency
                    FROM journal_entries j WHERE j.ikal_company_id = ? AND j.deleted_at IS NULL
                      AND j.created_at >= ? AND j.created_at < ?
                    """, "j", request, args, true);
            default -> throw new IllegalArgumentException("unsupported report code");
        };
    }

    private Query inventoryQuery(ReportRunRequest request, List<Object> args) {
        StringBuilder sql = new StringBuilder("""
                SELECT m.movement_type AS dimension, count(*) AS record_count,
                       COALESCE(sum(m.quantity_delta), 0) AS amount, NULL::varchar AS currency
                FROM stock_movements m JOIN storage_locations l ON l.id = m.storage_location_id
                WHERE m.ikal_company_id = ? AND m.occurred_at >= ? AND m.occurred_at < ?
                """);
        if (request.outletId() != null) { sql.append(" AND l.outlet_id = ?"); args.add(request.outletId()); }
        if (request.kitchenId() != null) { sql.append(" AND l.kitchen_id = ?"); args.add(request.kitchenId()); }
        sql.append(" GROUP BY m.movement_type ORDER BY m.movement_type");
        return new Query(sql.toString(), args, false);
    }

    private Query scoped(String base, String alias, ReportRunRequest request, List<Object> args, boolean money) {
        StringBuilder sql = new StringBuilder(base);
        if (request.legalEntityId() != null && !"c".equals(alias)) { sql.append(" AND ").append(alias).append(".legal_entity_id = ?"); args.add(request.legalEntityId()); }
        if (request.brandId() != null) {
            String column = "c".equals(alias) ? "c.brand_id" : alias + ".brand_id";
            sql.append(" AND ").append(column).append(" = ?"); args.add(request.brandId());
        }
        if (request.outletId() != null && "o".equals(alias)) { sql.append(" AND o.outlet_id = ?"); args.add(request.outletId()); }
        if (request.kitchenId() != null && "o".equals(alias)) { sql.append(" AND o.kitchen_id = ?"); args.add(request.kitchenId()); }
        sql.append(" GROUP BY ").append(alias).append(".status");
        if (money) sql.append(", ").append(alias).append(".currency");
        sql.append(" ORDER BY ").append(alias).append(".status");
        return new Query(sql.toString(), args, money);
    }

    private Query grouped(String base, List<Object> args, boolean money) {
        return new Query(base + " GROUP BY dimension ORDER BY dimension", args, money);
    }

    private RequiredScope scope(CurrentUser user, UUID legal, UUID brand, UUID outlet, UUID kitchen) {
        if (kitchen != null) return RequiredScope.kitchen(kitchen);
        if (outlet != null) return RequiredScope.outlet(outlet);
        if (brand != null) return RequiredScope.brand(brand);
        if (legal != null) return RequiredScope.legalEntity(legal);
        return RequiredScope.ikalCompany(user.ikalCompanyId());
    }

    private static Map<String, UUID> scopeMap(ReportRunRequest request) {
        Map<String, UUID> values = new LinkedHashMap<>();
        if (request.legalEntityId() != null) values.put("legalEntityId", request.legalEntityId());
        if (request.brandId() != null) values.put("brandId", request.brandId());
        if (request.outletId() != null) values.put("outletId", request.outletId());
        if (request.kitchenId() != null) values.put("kitchenId", request.kitchenId());
        return Map.copyOf(values);
    }

    private Map<String, String> stringRow(Map<String, Object> row) {
        Map<String, String> value = new LinkedHashMap<>();
        value.put("dimension", Objects.toString(row.get("dimension"), ""));
        value.put("record_count", Objects.toString(row.get("record_count"), "0"));
        value.put("aggregate_value", decimal(row.get("amount")).toPlainString());
        value.put("currency", Objects.toString(row.get("currency"), ""));
        return Map.copyOf(value);
    }

    private static BigDecimal decimal(Object value) {
        if (value instanceof BigDecimal decimal) return decimal;
        return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
    }

    private static Spec requireSpec(String code) {
        Spec spec = SPECS.get(code);
        if (spec == null) throw new IllegalArgumentException("unsupported report code");
        return spec;
    }

    private static ReportDefinitionResponse definition(String code, String en, String ar, Spec spec) {
        List<ParameterDefinition> params = new ArrayList<>(DATE_PARAMETERS);
        for (String scope : spec.scopeTypes()) {
            if (!"IKAL_COMPANY".equals(scope)) params.add(new ParameterDefinition(
                    scopeKey(scope), "SCOPE_SELECTOR", false, scopeLabel(scope), scopeLabelAr(scope), List.of()));
        }
        return new ReportDefinitionResponse(code, en, ar, spec.category(), spec.permission(),
                spec.scopeTypes(), List.copyOf(params), List.of("CARDS", "CHART", "TABLE"),
                spec.drillDown(), spec.maximumExportRows());
    }

    private static String scopeKey(String scope) { return switch (scope) {
        case "LEGAL_ENTITY" -> "legalEntityId"; case "BRAND" -> "brandId";
        case "OUTLET" -> "outletId"; case "KITCHEN" -> "kitchenId"; default -> scope;
    }; }
    private static String scopeLabel(String scope) { return scope.replace('_', ' ').toLowerCase(); }
    private static String scopeLabelAr(String scope) { return switch (scope) {
        case "LEGAL_ENTITY" -> "الكيان القانوني"; case "BRAND" -> "العلامة التجارية";
        case "OUTLET" -> "الفرع"; case "KITCHEN" -> "المطبخ"; default -> scope;
    }; }

    private record Query(String sql, List<Object> args, boolean money) {}
    private record Spec(String category, String permission, List<String> scopeTypes,
            String drillDown, String dimension, String metricEn, String metricAr) {
        int maximumExportRows() { return MAX_EXPORT_ROWS; }
    }
}
