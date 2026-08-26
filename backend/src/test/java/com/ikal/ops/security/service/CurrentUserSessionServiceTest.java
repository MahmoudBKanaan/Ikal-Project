package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.repository.IkalCompanyRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.UserRoleRepository;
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
    @Mock IkalCompanyRepository companyRepository;
    @Mock UserRoleRepository userRoleRepository;

    @Test
    void returnsServerResolvedInternalProjection() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AppUser user = org.mockito.Mockito.mock(AppUser.class);
        IkalCompany company = org.mockito.Mockito.mock(IkalCompany.class);
        when(user.getUserType()).thenReturn(UserType.INTERNAL);
        when(user.getStatus()).thenReturn(com.ikal.ops.security.domain.UserStatus.ACTIVE);
        when(company.getNameEn()).thenReturn("Ikal");
        when(company.getNameAr()).thenReturn("إيكال");
        CurrentUser current = new CurrentUser(userId, companyId, "subject",
                Set.of("brand.read", "system.dev.simulate"), Set.of());
        when(userRepository.findAccessibleById(current.userId(), companyId)).thenReturn(Optional.of(user));
        when(companyRepository.findAccessibleById(companyId)).thenReturn(Optional.of(company));
        when(userRoleRepository.hasActiveDevSuperAdminRole(userId, companyId)).thenReturn(true);

        var response = new CurrentUserSessionService(
                userRepository, companyRepository, userRoleRepository).load(current);

        assertThat(response.userType()).isEqualTo(UserType.INTERNAL);
        assertThat(response.effectivePermissions()).contains("brand.read", "system.dev.simulate");
        assertThat(response.devControlsAvailable()).isTrue();
        assertThat(response.ikalCompanyNameEn()).isEqualTo("Ikal");
        assertThat(response.ikalCompanyNameAr()).isEqualTo("إيكال");
    }

    @Test
    void returnsServerResolvedCustomerProjectionForMobileSessionRestoration() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AppUser user = org.mockito.Mockito.mock(AppUser.class);
        IkalCompany company = org.mockito.Mockito.mock(IkalCompany.class);
        when(user.getUserType()).thenReturn(UserType.CUSTOMER);
        when(user.getStatus()).thenReturn(com.ikal.ops.security.domain.UserStatus.ACTIVE);
        when(company.getNameEn()).thenReturn("Ikal");
        when(company.getNameAr()).thenReturn("إيكال");
        CurrentUser current = new CurrentUser(userId, companyId, "subject", Set.of(), Set.of());
        when(userRepository.findAccessibleById(current.userId(), companyId)).thenReturn(Optional.of(user));
        when(companyRepository.findAccessibleById(companyId)).thenReturn(Optional.of(company));

        var response = new CurrentUserSessionService(
                userRepository, companyRepository, userRoleRepository).load(current);

        assertThat(response.userType()).isEqualTo(UserType.CUSTOMER);
        assertThat(response.status()).isEqualTo(com.ikal.ops.security.domain.UserStatus.ACTIVE);
        assertThat(response.ikalCompanyNameEn()).isEqualTo("Ikal");
        assertThat(response.devControlsAvailable()).isFalse();
    }
}
