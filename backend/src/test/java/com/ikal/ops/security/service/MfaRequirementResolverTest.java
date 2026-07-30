package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.repository.AppUserRepository;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MfaRequirementResolverTest {
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private AppUserRepository userRepository;
    @Mock private PrivilegedMfaPolicy policy;
    @Mock private AppUser user;

    @Test
    void resolvesRequirementFromCurrentDatabaseBackedUserAndPrivileges() {
        UUID userId = UUID.randomUUID();
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                userId, UUID.randomUUID(), "subject", Set.of(), Set.of()));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getUserType()).thenReturn(UserType.INTERNAL);
        when(policy.requiresMfa(userId, UserType.INTERNAL)).thenReturn(true);

        assertThat(new MfaRequirementResolver(currentUserResolver, userRepository, policy)
                .currentUserRequiresMfa()).isTrue();
    }

    @Test
    void accountMfaFlagCannotDisableMfaRequiredByPrivilege() {
        UUID userId = UUID.randomUUID();
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                userId, UUID.randomUUID(), "subject", Set.of(), Set.of()));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getUserType()).thenReturn(UserType.INTERNAL);
        when(user.isMfaEnabled()).thenReturn(false);
        when(policy.requiresMfa(userId, UserType.INTERNAL)).thenReturn(true);

        assertThat(new MfaRequirementResolver(currentUserResolver, userRepository, policy)
                .currentUserRequiresMfa()).isTrue();
    }

    @Test
    void doesNotApplyPrivilegedInternalPolicyToCustomer() {
        UUID userId = UUID.randomUUID();
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                userId, UUID.randomUUID(), "subject", Set.of(), Set.of()));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getUserType()).thenReturn(UserType.CUSTOMER);

        assertThat(new MfaRequirementResolver(currentUserResolver, userRepository, policy)
                .currentUserRequiresMfa()).isFalse();
        verify(policy, never()).requiresMfa(userId, UserType.CUSTOMER);
    }
}
