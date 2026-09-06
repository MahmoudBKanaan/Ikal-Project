package com.ikal.ops.mgmt.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.organization.dto.CompanyResponse;
import com.ikal.ops.organization.service.CompanyReadService;
import com.ikal.ops.organization.service.CompanyUpdateService;
import com.ikal.ops.organization.dto.UpdateCompanyRequest;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Temporary IFM support endpoints: JDBC/stubs plus a few domain calls on the
 * wrong controller. Not final. ADR-051; contracts/reports/generic-completeness.json.
 */
@RestController
@RequestMapping("/api/v1")
public class IfmSupportController {
    private final CompanyReadService companyRead;
    private final CompanyUpdateService companyUpdate;
    private final PermissionService permissions;
    private final JdbcTemplate jdbc;
    private final Environment environment;
    private final String issuer;
    private final boolean mfaRequired;

    public IfmSupportController(
            CompanyReadService companyRead,
            CompanyUpdateService companyUpdate,
            PermissionService permissions,
            JdbcTemplate jdbc,
            Environment environment,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer,
            @Value("${ikal.auth.mfa-required:false}") boolean mfaRequired) {
        this.companyRead = Objects.requireNonNull(companyRead);
        this.companyUpdate = Objects.requireNonNull(companyUpdate);
        this.permissions = Objects.requireNonNull(permissions);
        this.jdbc = Objects.requireNonNull(jdbc);
        this.environment = Objects.requireNonNull(environment);
        this.issuer = Objects.requireNonNull(issuer).replaceAll("/+$", "");
        this.mfaRequired = mfaRequired;
    }

    @GetMapping("/security/auth-policy")
    @PreAuthorize("hasAnyAuthority('security.read','security.role.read','security.user.read')")
    public ApiResponse<Map<String, Object>> authPolicy() {
        boolean development = environment.acceptsProfiles(Profiles.of("dev", "local", "demo"));
        return ApiResponse.success(Map.of(
                "environment", activeEnvironment(),
                "issuer", issuer,
                "mfaRequired", mfaRequired,
                "mfaDisabledReason", mfaRequired ? "not-applicable" : development ? "dev-profile" : "not-configured",
                "identityProvider", environment.acceptsProfiles(Profiles.of("demo")) ? "local-password" : "keycloak",
                "productionHardeningRequired", development
        ));
    }

    @GetMapping("/integrations/identity/health")
    @PreAuthorize("hasAnyAuthority('security.read','integration.manage','integration.provider.read')")
    public ApiResponse<Map<String, Object>> identityHealth(CurrentUser user) {
        Boolean faulted = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM dev_provider_faults
                    WHERE ikal_company_id = ? AND active
                      AND lower(provider) IN ('all', 'keycloak', 'identity')
                )
                """, Boolean.class, user.ikalCompanyId());
        boolean development = environment.acceptsProfiles(Profiles.of("dev", "local", "demo"));
        return ApiResponse.success(mapOf(
                "status", Boolean.TRUE.equals(faulted) ? "DEGRADED" : "UP",
                "provider", environment.acceptsProfiles(Profiles.of("demo")) ? "local-password" : "keycloak",
                "mfaRequired", mfaRequired,
                "mfaDisabledReason", mfaRequired ? null : development ? "dev-profile" : "not-configured",
                "secretsExposed", false,
                "checkedAt", Instant.now()));
    }

    private String activeEnvironment() {
        String[] profiles = environment.getActiveProfiles();
        return profiles.length == 0 ? "default" : String.join(",", profiles);
    }

    @GetMapping("/accounting/invoices")
    @PreAuthorize("hasAnyAuthority('accounting.manage','accounting.invoice.read','vat.read')")
    public ApiResponse<List<Map<String, Object>>> accountingInvoices(CurrentUser user) {
        requireCompany(user, "accounting.manage", "vat.read", "accounting.invoice.read");
        return ApiResponse.success(jdbc.query(
                """
                SELECT id, invoice_number, status, tax_inclusive_total, currency, issued_at
                FROM customer_invoices
                WHERE ikal_company_id = ? AND deleted_at IS NULL
                ORDER BY issued_at DESC
                """,
                (rs, row) -> mapOf(
                        "id", rs.getObject("id", UUID.class),
                        "invoiceNumber", rs.getString("invoice_number"),
                        "status", rs.getString("status"),
                        "total", rs.getBigDecimal("tax_inclusive_total") == null
                                ? null : rs.getBigDecimal("tax_inclusive_total").toPlainString(),
                        "currency", rs.getString("currency"),
                        "issuedAt", rs.getTimestamp("issued_at") == null
                                ? null : rs.getTimestamp("issued_at").toInstant()),
                user.ikalCompanyId()));
    }

    @GetMapping("/organization/company")
    @PreAuthorize("hasAnyAuthority('organization.manage','organization.company.read','organization.read')")
    public ApiResponse<CompanyResponse> company() {
        return ApiResponse.success(companyRead.getCompany());
    }

    @PatchMapping("/organization/company")
    @PreAuthorize("hasAnyAuthority('organization.manage','organization.company.manage')")
    public ApiResponse<CompanyResponse> updateCompany(@Valid @RequestBody UpdateCompanyRequest request) {
        return ApiResponse.success(companyUpdate.updateCompany(request));
    }

    @GetMapping("/customers/{id}/orders")
    @PreAuthorize("hasAnyAuthority('customer.read','orders.order.read')")
    public ApiResponse<List<Map<String, Object>>> customerOrders(CurrentUser user, @PathVariable UUID id) {
        requireCompany(user, "customer.read");
        requireCustomerInCompany(user, id);
        return ApiResponse.success(jdbc.query(
                """
                SELECT id, order_number, status, grand_total, currency, created_at
                FROM orders
                WHERE customer_id = ? AND ikal_company_id = ? AND deleted_at IS NULL
                ORDER BY created_at DESC
                """,
                (rs, row) -> mapOf(
                        "id", rs.getObject("id", UUID.class),
                        "orderNumber", rs.getString("order_number"),
                        "status", rs.getString("status"),
                        "total", rs.getBigDecimal("grand_total") == null
                                ? null : rs.getBigDecimal("grand_total").toPlainString(),
                        "currency", rs.getString("currency"),
                        "createdAt", rs.getTimestamp("created_at").toInstant()),
                id,
                user.ikalCompanyId()));
    }

    @GetMapping("/customers/{id}/complaints")
    @PreAuthorize("hasAnyAuthority('customer.read','complaint.read')")
    public ApiResponse<List<Map<String, Object>>> customerComplaints(CurrentUser user, @PathVariable UUID id) {
        requireCompany(user, "customer.read");
        requireCustomerInCompany(user, id);
        return ApiResponse.success(jdbc.query(
                """
                SELECT c.id, c.subject, c.status, c.created_at
                FROM complaints c
                JOIN brands b ON b.id = c.brand_id
                WHERE c.customer_id = ? AND b.ikal_company_id = ? AND c.deleted_at IS NULL
                ORDER BY c.created_at DESC
                """,
                (rs, row) -> mapOf(
                        "id", rs.getObject("id", UUID.class),
                        "subject", rs.getString("subject"),
                        "status", rs.getString("status"),
                        "createdAt", rs.getTimestamp("created_at").toInstant()),
                id,
                user.ikalCompanyId()));
    }

    @GetMapping("/customers/{id}/ratings")
    @PreAuthorize("hasAnyAuthority('customer.read')")
    public ApiResponse<List<Map<String, Object>>> customerRatings(CurrentUser user, @PathVariable UUID id) {
        requireCompany(user, "customer.read");
        requireCustomerInCompany(user, id);
        return ApiResponse.success(jdbc.query(
                """
                SELECT id, rating, status, created_at
                FROM customer_ratings
                WHERE customer_id = ? AND deleted_at IS NULL
                ORDER BY created_at DESC
                """,
                (rs, row) -> mapOf(
                        "id", rs.getObject("id", UUID.class),
                        "score", rs.getInt("rating"),
                        "status", rs.getString("status"),
                        "createdAt", rs.getTimestamp("created_at").toInstant()),
                id));
    }

    @GetMapping("/customers/{id}/consents")
    @PreAuthorize("hasAnyAuthority('customer.read','crm.consent.read')")
    public ApiResponse<List<Map<String, Object>>> customerConsents(CurrentUser user, @PathVariable UUID id) {
        requireCompany(user, "customer.read");
        requireCustomerInCompany(user, id);
        return ApiResponse.success(jdbc.query(
                """
                SELECT id, type, granted, granted_at, withdrawn_at, source
                FROM customer_consents
                WHERE customer_id = ? AND deleted_at IS NULL
                ORDER BY granted_at DESC
                """,
                (rs, row) -> mapOf(
                        "id", rs.getObject("id", UUID.class),
                        "type", rs.getString("type"),
                        "granted", rs.getBoolean("granted"),
                        "grantedAt", rs.getTimestamp("granted_at") == null
                                ? null : rs.getTimestamp("granted_at").toInstant(),
                        "withdrawnAt", rs.getTimestamp("withdrawn_at") == null
                                ? null : rs.getTimestamp("withdrawn_at").toInstant(),
                        "source", rs.getString("source")),
                id));
    }

    private void requireCompany(CurrentUser user, String... codes) {
        RequiredScope scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        for (String code : codes) {
            if (permissions.hasPermission(user, code, scope)) {
                permissions.require(user, code, scope);
                return;
            }
        }
        permissions.require(user, codes[0], scope);
    }

    private void requireCustomerInCompany(CurrentUser user, UUID customerId) {
        Boolean visible = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM customers
                    WHERE id = ? AND ikal_company_id = ? AND deleted_at IS NULL
                )
                """,
                Boolean.class,
                customerId,
                user.ikalCompanyId());
        if (!Boolean.TRUE.equals(visible)) {
            throw NotFoundOrAccessDeniedException.forResource("customer");
        }
    }

    private long count(String table, UUID companyId) {
        Long value = jdbc.queryForObject(
                "SELECT count(*) FROM " + table + " WHERE ikal_company_id = ? AND deleted_at IS NULL",
                Long.class,
                companyId);
        return value == null ? 0L : value;
    }

    private long countDocuments(String family, UUID companyId) {
        Long value = jdbc.queryForObject(
                """
                SELECT count(*) FROM management_documents
                WHERE ikal_company_id = ? AND family = ? AND deleted_at IS NULL
                """,
                Long.class,
                companyId,
                family);
        return value == null ? 0L : value;
    }

    private static Map<String, Object> mapOf(Object... values) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int index = 0; index < values.length; index += 2) {
            map.put(String.valueOf(values[index]), values[index + 1]);
        }
        return map;
    }

}
