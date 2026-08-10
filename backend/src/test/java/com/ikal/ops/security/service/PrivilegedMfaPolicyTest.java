package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.UserPermissionQueryService;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.repository.AppUserRepository;
import java.util.Optional;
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
    @Mock private AppUserRepository userRepository;

    @Test
    void requiresMfaForPrivilegedInternalAndEmployeeUsers() {
        PrivilegedMfaPolicy policy = policy(Set.of());
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());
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
        PrivilegedMfaPolicy policy = policy(Set.of());
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());
        when(permissionQueryService.getEffectivePermissions(userId)).thenReturn(Set.of(permission));

        assertThat(policy.requiresMfa(userId, UserType.INTERNAL)).isTrue();
    }

    @Test
    void doesNotRequireMfaForUnprivilegedOrPublicUserTypes() {
        PrivilegedMfaPolicy policy = policy(Set.of());
        UUID internalId = UUID.randomUUID();
        when(userRepository.findById(internalId)).thenReturn(Optional.empty());
        when(permissionQueryService.getEffectivePermissions(internalId)).thenReturn(Set.of("brand.read"));
        assertThat(policy.requiresMfa(internalId, UserType.INTERNAL)).isFalse();

        UUID customerId = UUID.randomUUID();
        assertThat(policy.requiresMfa(customerId, UserType.CUSTOMER)).isFalse();
        verify(permissionQueryService, never()).getEffectivePermissions(customerId);
    }

    @Test
    void exemptsOnlyTheConfiguredEmailFromPrivilegedMfa() {
        PrivilegedMfaPolicy policy = policy(Set.of("admin@ikal.test"));
        UUID exemptUserId = UUID.randomUUID();
        AppUser exemptUser = org.mockito.Mockito.mock(AppUser.class);
        when(exemptUser.getEmail()).thenReturn("ADMIN@IKAL.TEST");
        when(userRepository.findById(exemptUserId)).thenReturn(Optional.of(exemptUser));

        assertThat(policy.requiresMfa(exemptUserId, UserType.INTERNAL)).isFalse();
        verify(permissionQueryService, never()).getEffectivePermissions(exemptUserId);

        UUID otherUserId = UUID.randomUUID();
        AppUser otherUser = org.mockito.Mockito.mock(AppUser.class);
        when(otherUser.getEmail()).thenReturn("other.admin@ikal.test");
        when(userRepository.findById(otherUserId)).thenReturn(Optional.of(otherUser));
        when(permissionQueryService.getEffectivePermissions(otherUserId))
                .thenReturn(Set.of("system.admin"));

        assertThat(policy.requiresMfa(otherUserId, UserType.INTERNAL)).isTrue();
    }

    private PrivilegedMfaPolicy policy(Set<String> exemptEmails) {
        return new PrivilegedMfaPolicy(permissionQueryService, userRepository, exemptEmails);
    }
}
