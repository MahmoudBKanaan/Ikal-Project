package com.ikal.ops.organization.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.organization.domain.CompanyStatus;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.repository.IkalCompanyRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class CompanyReadServiceTest {

    @Mock private IkalCompanyRepository repository;
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private PermissionService permissionService;

    @Test
    void readsAuthenticatedCompanyWithAllSkbFields() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        IkalCompany company = mock(IkalCompany.class);
        when(currentUserResolver.currentUser()).thenReturn(user);
        when(repository.findAccessibleById(companyId)).thenReturn(Optional.of(company));
        when(company.getId()).thenReturn(companyId);
        when(company.getNameEn()).thenReturn("Ikal");
        when(company.getNameAr()).thenReturn("إكال");
        when(company.getCode()).thenReturn("IKAL");
        when(company.getCountryCode()).thenReturn("SA");
        when(company.getTimezone()).thenReturn("Asia/Riyadh");
        when(company.getDefaultCurrency()).thenReturn("SAR");
        when(company.getStatus()).thenReturn(CompanyStatus.ACTIVE);

        var response = service().getCompany();

        assertThat(response.id()).isEqualTo(companyId);
        assertThat(response.nameEn()).isEqualTo("Ikal");
        assertThat(response.nameAr()).isEqualTo("إكال");
        assertThat(response.code()).isEqualTo("IKAL");
        assertThat(response.countryCode()).isEqualTo("SA");
        assertThat(response.timezone()).isEqualTo("Asia/Riyadh");
        assertThat(response.defaultCurrency()).isEqualTo("SAR");
        assertThat(response.status()).isEqualTo(CompanyStatus.ACTIVE);
        verify(permissionService).require(
                user, "organization.company.read", RequiredScope.ikalCompany(companyId));
        verify(repository).findAccessibleById(companyId);
    }

    @Test
    void deniesCompanyReadBeforeRepositoryAccessWhenPermissionIsMissing() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        RequiredScope scope = RequiredScope.ikalCompany(companyId);
        when(currentUserResolver.currentUser()).thenReturn(user);
        doThrow(new AccessDeniedException("Missing permission: organization.company.read"))
                .when(permissionService).require(user, "organization.company.read", scope);

        assertThatThrownBy(() -> service().getCompany())
                .isInstanceOf(AccessDeniedException.class);

        verify(repository, never()).findAccessibleById(companyId);
    }

    @Test
    void hidesMissingOrSoftDeletedCompanyBehindSafeError() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        when(currentUserResolver.currentUser()).thenReturn(user);
        when(repository.findAccessibleById(companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().getCompany())
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessageContaining("company");
    }

    private CompanyReadService service() {
        return new CompanyReadService(repository, currentUserResolver, permissionService);
    }

    private static CurrentUser user(UUID companyId) {
        return new CurrentUser(
                UUID.randomUUID(), companyId, "subject",
                Set.of("organization.company.read"), Set.of());
    }
}
