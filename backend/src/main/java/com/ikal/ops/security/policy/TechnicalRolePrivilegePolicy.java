package com.ikal.ops.security.policy;

import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.security.domain.Permission;
import com.ikal.ops.security.domain.Role;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * SYSTEM_ADMIN and other technical roles are identity, security, integrations and
 * configuration. They must not imply unrelated HR, payroll, accounting, order, payment
 * or customer privileges (KB §19 SYSTEM_ADMIN; V44 seed).
 */
public final class TechnicalRolePrivilegePolicy {

    static final Set<String> TECHNICAL_ROLE_CODES = Set.of(
            "system.admin", "dev_super_admin", "dev.full.access");

    static final Set<String> UNRELATED_DOMAINS = Set.of(
            "hr", "payroll", "accounting", "finance", "order", "payment", "customer", "recruitment");

    private TechnicalRolePrivilegePolicy() {}

    public static boolean isTechnicalRoleCode(String code) {
        return code != null && TECHNICAL_ROLE_CODES.contains(normalize(code));
    }

    public static boolean isUnrelatedHrOrFinance(Permission permission) {
        if (permission == null || permission.getCode() == null) {
            return false;
        }
        String domain = permission.getDomain() == null ? "" : normalize(permission.getDomain());
        if (UNRELATED_DOMAINS.contains(domain)) {
            return true;
        }
        String code = normalize(permission.getCode());
        return UNRELATED_DOMAINS.stream().anyMatch(prefix -> code.startsWith(prefix + "."));
    }

    public static void rejectUnrelatedHrFinance(Role role, Permission permission) {
        Objects.requireNonNull(role, "role is required");
        Objects.requireNonNull(permission, "permission is required");
        if (isTechnicalRoleCode(role.getCode()) && isUnrelatedHrOrFinance(permission)) {
            throw BusinessRuleException.generic();
        }
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
