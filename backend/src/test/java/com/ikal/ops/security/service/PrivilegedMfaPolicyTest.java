package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.UserPermissionQueryService;
import com.ikal.ops.security.domain.UserType;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PrivilegedMfaPolicyTest {
    @Mock private UserPermissionQueryService permissionQueryService;

    @Test
    void requiresMfaForPrivilegedInternalAndEmployeeUsers() {
        PrivilegedMfaPolicy policy = new PrivilegedMfaPolicy(permissionQueryService);
        UUID userId = UUID.randomUUID();
        when(permissionQueryService.getEffectivePermissions(userId))
                .thenReturn(Set.of("security.user.manage"));

        assertThat(policy.requiresMfa(userId, UserType.INTERNAL)).isTrue();
        assertThat(policy.requiresMfa(userId, UserType.EMPLOYEE)).isTrue();
    }

    @ParameterizedTest(name = "requires MFA for privileged permission {0}")
    @ValueSource(strings = {
        "ikal.ceo",
        "system.admin",
        "security.permission.manage",
        "security.role.manage",
        "security.user.manage",
        "audit.security.read"
    })
    void requiresMfaForEveryPrivilegedPermission(String permission) {
        PrivilegedMfaPolicy policy = new PrivilegedMfaPolicy(permissionQueryService);
        UUID userId = UUID.randomUUID();
        when(permissionQueryService.getEffectivePermissions(userId)).thenReturn(Set.of(permission));

        assertThat(policy.requiresMfa(userId, UserType.INTERNAL)).isTrue();
    }

    @Test
    void doesNotRequireMfaForUnprivilegedOrPublicUserTypes() {
        PrivilegedMfaPolicy policy = new PrivilegedMfaPolicy(permissionQueryService);
        UUID internalId = UUID.randomUUID();
        when(permissionQueryService.getEffectivePermissions(internalId)).thenReturn(Set.of("brand.read"));
        assertThat(policy.requiresMfa(internalId, UserType.INTERNAL)).isFalse();

        UUID customerId = UUID.randomUUID();
        assertThat(policy.requiresMfa(customerId, UserType.CUSTOMER)).isFalse();
        verify(permissionQueryService, never()).getEffectivePermissions(customerId);
    }
}
