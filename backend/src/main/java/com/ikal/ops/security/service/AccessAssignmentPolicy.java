package com.ikal.ops.security.service;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.UserType;
import java.util.Locale;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;

/** Central compatibility policy for administrative role and exact-scope grants. */
final class AccessAssignmentPolicy {

    private static final Set<String> COMPANY_SCOPE_ROLES = Set.of(
            "ceo", "system.admin", "system_admin", "dev_super_admin", "dev.full.access",
            "operations_manager", "finance_manager", "hr_manager", "marketing_manager",
            "content_manager", "customer_service_manager");
    private static final Set<String> EMPLOYEE_ROLES = Set.of(
            "employee", "delivery.courier", "salesperson", "cashier");

    private AccessAssignmentPolicy() {
    }

    static void requireRoleCompatible(UserType userType, String roleCode) {
        String code = normalize(roleCode);
        switch (userType) {
            case CUSTOMER, APPLICANT ->
                    deny("Customer and applicant accounts cannot receive management roles");
            case EMPLOYEE -> {
                if (!EMPLOYEE_ROLES.contains(code)) {
                    deny("Employee accounts can receive only approved operational roles");
                }
            }
            case SYSTEM -> {
                if (!Set.of("system.admin", "system_admin", "dev_super_admin", "dev.full.access")
                        .contains(code)) {
                    deny("System accounts can receive only approved technical roles");
                }
            }
            case INTERNAL -> {
                if ("delivery.courier".equals(code)) {
                    deny("Courier access belongs to employee accounts");
                }
            }
        }
    }

    static void requireScopeCompatible(
            UserType userType, ScopeType scopeType, Set<String> activeRoleCodes, CurrentUser actor) {
        if (scopeType == ScopeType.SELF) {
            deny("SELF is identity-derived and cannot be assigned");
        }
        if (userType == UserType.CUSTOMER || userType == UserType.APPLICANT) {
            deny("Customer and applicant accounts cannot receive management scopes");
        }
        Set<String> normalizedRoles = activeRoleCodes.stream()
                .map(AccessAssignmentPolicy::normalize)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        if (scopeType == ScopeType.IKAL_COMPANY) {
            if (userType != UserType.INTERNAL
                    || normalizedRoles.stream().noneMatch(COMPANY_SCOPE_ROLES::contains)) {
                deny("Company scope is restricted to approved internal management roles");
            }
            if (actor == null || !actor.isSystemAdmin()) {
                deny("Company scope may be assigned only by a privileged administrator");
            }
        }
        if (userType == UserType.EMPLOYEE
                && (scopeType == ScopeType.IKAL_COMPANY || scopeType == ScopeType.LEGAL_ENTITY)) {
            deny("Employee accounts receive SELF and narrowly approved operational scopes only");
        }
        if (normalizedRoles.contains("delivery.courier")
                && scopeType != ScopeType.BRAND && scopeType != ScopeType.OUTLET) {
            deny("Couriers can receive only assignment-related brand and outlet scopes");
        }
    }

    static boolean qualifiesForCompanyScope(UserType userType, Set<String> roleCodes) {
        return userType == UserType.INTERNAL
                && roleCodes.stream()
                        .map(AccessAssignmentPolicy::normalize)
                        .anyMatch(COMPANY_SCOPE_ROLES::contains);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static void deny(String message) {
        throw new AccessDeniedException(message);
    }
}
