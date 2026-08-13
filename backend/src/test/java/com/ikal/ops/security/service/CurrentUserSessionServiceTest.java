package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.CurrentUser;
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
class CurrentUserSessionServiceTest {

    @Mock AppUserRepository userRepository;

    @Test
    void returnsServerResolvedInternalProjection() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AppUser user = org.mockito.Mockito.mock(AppUser.class);
        when(user.getUserType()).thenReturn(UserType.INTERNAL);
        when(user.getStatus()).thenReturn(com.ikal.ops.security.domain.UserStatus.ACTIVE);
        CurrentUser current = new CurrentUser(userId, companyId, "subject", Set.of("brand.read"), Set.of());
        when(userRepository.findAccessibleById(current.userId(), companyId)).thenReturn(Optional.of(user));

        var response = new CurrentUserSessionService(userRepository).load(current);

        assertThat(response.userType()).isEqualTo(UserType.INTERNAL);
        assertThat(response.effectivePermissions()).containsExactly("brand.read");
    }

    @Test
    void returnsServerResolvedCustomerProjectionForMobileSessionRestoration() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AppUser user = org.mockito.Mockito.mock(AppUser.class);
        when(user.getUserType()).thenReturn(UserType.CUSTOMER);
        when(user.getStatus()).thenReturn(com.ikal.ops.security.domain.UserStatus.ACTIVE);
        CurrentUser current = new CurrentUser(userId, companyId, "subject", Set.of(), Set.of());
        when(userRepository.findAccessibleById(current.userId(), companyId)).thenReturn(Optional.of(user));

        var response = new CurrentUserSessionService(userRepository).load(current);

        assertThat(response.userType()).isEqualTo(UserType.CUSTOMER);
        assertThat(response.status()).isEqualTo(com.ikal.ops.security.domain.UserStatus.ACTIVE);
    }
}
