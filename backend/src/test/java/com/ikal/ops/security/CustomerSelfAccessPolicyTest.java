package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.ikal.ops.audit.AuditService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class CustomerSelfAccessPolicyTest {

    @Mock
    private UserPermissionQueryService queryService;

    @Mock
    private AuditService auditService;

    @Test
    void customerCanAccessResourceOwnedByTheirAppUserId() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser customer = customer(appUserId, Set.of("customer.profile.read"), Set.of());
        RequiredScope scope = RequiredScope.self(appUserId);
        PermissionService service = service();

        assertThat(scope.type()).isEqualTo(ScopeType.SELF);
        assertThat(service.hasPermission(customer, "customer.profile.read", scope)).isTrue();
        service.require(customer, "customer.profile.read", scope);

        verify(auditService, never()).recordPermissionDenied(customer, "customer.profile.read", scope);
    }

    @Test
    void customerCannotAccessAnotherCustomersResourceAndAttemptIsAudited() {
        CurrentUser customer = customer(UUID.randomUUID(), Set.of("customer.order.read"), Set.of());
        RequiredScope otherCustomer = RequiredScope.self(UUID.randomUUID());
        PermissionService service = service();

        assertThat(service.hasPermission(customer, "customer.order.read", otherCustomer)).isFalse();
        assertThatThrownBy(() -> service.require(customer, "customer.order.read", otherCustomer))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: customer.order.read");

        verify(auditService).recordPermissionDenied(customer, "customer.order.read", otherCustomer);
    }

    @Test
    void selfIdentityDoesNotReplaceTheRequiredPermission() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser customer = customer(appUserId, Set.of(), Set.of());

        assertThat(service().hasPermission(
                        customer,
                        "customer.wallet.read",
                        RequiredScope.self(appUserId)))
                .isFalse();
    }

    @Test
    void storedSelfScopeCannotImpersonateAnotherCustomer() {
        UUID appUserId = UUID.randomUUID();
        UUID otherAppUserId = UUID.randomUUID();
        CurrentUser customer = customer(
                appUserId,
                Set.of("customer.profile.read"),
                Set.of(ResolvedScope.of(ScopeType.SELF, otherAppUserId)));

        assertThat(RequiredScope.self(appUserId).isSatisfiedBy(customer)).isTrue();
        assertThat(RequiredScope.self(otherAppUserId).isSatisfiedBy(customer)).isFalse();
    }

    @Test
    void matchingIdUnderAnotherScopeTypeDoesNotSatisfySelf() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser customer = customer(
                UUID.randomUUID(),
                Set.of("customer.profile.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, appUserId)));

        assertThat(RequiredScope.self(appUserId).isSatisfiedBy(customer)).isFalse();
    }

    @Test
    void ceoBroadScopeCannotBypassAnotherCustomersSelfBoundary() {
        CurrentUser ceo = customer(
                UUID.randomUUID(),
                Set.of("ikal.ceo", "customer.profile.read"),
                Set.of());

        assertThat(service().hasPermission(
                        ceo,
                        "customer.profile.read",
                        RequiredScope.self(UUID.randomUUID())))
                .isFalse();
    }

    @Test
    void selfAccessByPrivilegedUserIsIdentityAccessNotCeoBroadAccess() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser ceo = customer(appUserId, Set.of("ikal.ceo", "customer.profile.read"), Set.of());
        RequiredScope scope = RequiredScope.self(appUserId);

        service().require(ceo, "customer.profile.read", scope);

        verify(auditService, never()).recordCeoBroadAccess(ceo, "customer.profile.read", scope);
    }

    @Test
    void systemAdminCannotBypassAnotherCustomersSelfBoundary() {
        CurrentUser systemAdmin = customer(
                UUID.randomUUID(),
                Set.of("system.admin", "customer.profile.read"),
                Set.of());
        RequiredScope anotherCustomer = RequiredScope.self(UUID.randomUUID());

        assertThatThrownBy(() -> service().require(
                        systemAdmin, "customer.profile.read", anotherCustomer))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: customer.profile.read");

        verify(auditService).recordPermissionDenied(
                systemAdmin, "customer.profile.read", anotherCustomer);
    }

    @Test
    void requireAnyStillRequiresExactCustomerIdentityAndAuditsDenial() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser customer = customer(
                appUserId,
                Set.of("customer.profile.read", "customer.profile.manage"),
                Set.of());
        List<String> alternatives = List.of(
                "customer.profile.manage", "customer.profile.read");
        PermissionService service = service();

        service.requireAny(customer, alternatives, RequiredScope.self(appUserId));

        RequiredScope anotherCustomer = RequiredScope.self(UUID.randomUUID());
        assertThatThrownBy(() -> service.requireAny(customer, alternatives, anotherCustomer))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing any permission: customer.profile.manage,customer.profile.read");
        verify(auditService).recordPermissionDenied(
                customer,
                "customer.profile.manage,customer.profile.read",
                anotherCustomer);
    }

    private PermissionService service() {
        return new PermissionService(queryService, auditService);
    }

    private static CurrentUser customer(
            UUID appUserId,
            Set<String> permissions,
            Set<ResolvedScope> scopes) {
        return new CurrentUser(appUserId, UUID.randomUUID(), "customer-subject", permissions, scopes);
    }
}
