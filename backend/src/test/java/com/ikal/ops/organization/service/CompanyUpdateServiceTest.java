package com.ikal.ops.organization.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.organization.domain.CompanyStatus;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.dto.UpdateCompanyRequest;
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
class CompanyUpdateServiceTest {

    @Mock private IkalCompanyRepository repository;
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;

    @Test
    void updatesOnlySkbSupportedCompanyFieldsInsideAuthenticatedTenant() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        IkalCompany company = mock(IkalCompany.class);
        UpdateCompanyRequest request = new UpdateCompanyRequest(
                "Ikal Holding", "إكال القابضة", "Asia/Riyadh", "SAR");
        when(currentUserResolver.currentUser()).thenReturn(user);
        when(repository.findAccessibleById(companyId)).thenReturn(Optional.of(company));
        when(repository.save(company)).thenReturn(company);
        when(company.getId()).thenReturn(companyId);
        when(company.getNameEn()).thenReturn("Ikal", "Ikal Holding");
        when(company.getNameAr()).thenReturn("إكال", "إكال القابضة");
        when(company.getTimezone()).thenReturn("Asia/Dubai", "Asia/Riyadh");
        when(company.getDefaultCurrency()).thenReturn("USD", "SAR");
        when(company.getCode()).thenReturn("IKAL");
        when(company.getCountryCode()).thenReturn("SA");
        when(company.getStatus()).thenReturn(CompanyStatus.ACTIVE);

        var response = service().updateCompany(request);

        verify(permissionService).require(
                user, "organization.company.manage", RequiredScope.ikalCompany(companyId));
        verify(company).rename("Ikal Holding", "إكال القابضة");
        verify(company).changeTimezone("Asia/Riyadh");
        verify(company).changeDefaultCurrency("SAR");
        verify(repository).save(company);
        verify(auditService).recordCompanyUpdated(
                companyId, user.userId(), Set.of("nameEn", "nameAr", "timezone", "defaultCurrency"));
        assertThat(response.id()).isEqualTo(companyId);
        assertThat(response.nameEn()).isEqualTo("Ikal Holding");
        assertThat(response.nameAr()).isEqualTo("إكال القابضة");
        assertThat(response.code()).isEqualTo("IKAL");
        assertThat(response.countryCode()).isEqualTo("SA");
        assertThat(response.status()).isEqualTo(CompanyStatus.ACTIVE);
    }

    @Test
    void deniesCompanyUpdateBeforeRepositoryAccessWhenPermissionIsMissing() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        RequiredScope scope = RequiredScope.ikalCompany(companyId);
        when(currentUserResolver.currentUser()).thenReturn(user);
        doThrow(new AccessDeniedException("Missing permission: organization.company.manage"))
                .when(permissionService).require(user, "organization.company.manage", scope);

        assertThatThrownBy(() -> service().updateCompany(request()))
                .isInstanceOf(AccessDeniedException.class);

        verify(repository, never()).findAccessibleById(companyId);
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void hidesMissingOrSoftDeletedCompanyWithoutSaving() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        when(currentUserResolver.currentUser()).thenReturn(user);
        when(repository.findAccessibleById(companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().updateCompany(request()))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessageContaining("company");

        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void doesNotWriteOrAuditWhenCompanyValuesDoNotChange() {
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

        service().updateCompany(request());

        verify(repository, never()).save(company);
        verify(auditService, never()).recordCompanyUpdated(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    private CompanyUpdateService service() {
        return new CompanyUpdateService(repository, currentUserResolver, permissionService, auditService);
    }

    private static UpdateCompanyRequest request() {
        return new UpdateCompanyRequest("Ikal", "إكال", "Asia/Riyadh", "SAR");
    }

    private static CurrentUser user(UUID companyId) {
        return new CurrentUser(
                UUID.randomUUID(), companyId, "subject",
                Set.of("organization.company.manage"), Set.of());
    }
}
