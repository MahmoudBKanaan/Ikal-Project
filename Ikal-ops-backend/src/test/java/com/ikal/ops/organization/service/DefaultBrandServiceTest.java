package com.ikal.ops.organization.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.organization.domain.Brand;
import com.ikal.ops.organization.domain.BrandPositioning;
import com.ikal.ops.organization.domain.BrandStatus;
import com.ikal.ops.organization.domain.BrandType;
import com.ikal.ops.organization.dto.BrandSearchQuery;
import com.ikal.ops.organization.dto.CreateBrandCommand;
import com.ikal.ops.organization.dto.UpdateBrandCommand;
import com.ikal.ops.organization.mapper.BrandMapper;
import com.ikal.ops.organization.repository.BrandRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class DefaultBrandServiceTest {

    @Mock
    private BrandRepository brandRepository;

    @Mock
    private PermissionService permissionService;

    @Mock
    private AuditService auditService;

    private DefaultBrandService service;

    @BeforeEach
    void setUp() {
        BrandMapper mapper = Mappers.getMapper(BrandMapper.class);
        service = new DefaultBrandService(brandRepository, permissionService, auditService, mapper);
    }

    @Test
    void createsBrandWithCompanyManagePermissionAndAuditsChange() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"), Set.of());
        when(brandRepository.save(any(Brand.class))).thenAnswer(invocation -> {
            Brand brand = invocation.getArgument(0);
            setId(brand, brandId);
            return brand;
        });

        var response = service.createBrand(
                new CreateBrandCommand(
                        companyId,
                        " SH Hala ",
                        " SH Hala AR ",
                        " SHH ",
                        BrandType.RESTAURANT,
                        BrandPositioning.CORE,
                        " Saudi food ",
                        " Saudi food AR "),
                user);

        assertThat(response.id()).isEqualTo(brandId);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.nameEn()).isEqualTo("SH Hala");
        assertThat(response.brandCode()).isEqualTo("SHH");
        assertThat(response.brandType()).isEqualTo(BrandType.RESTAURANT);
        assertThat(response.positioning()).isEqualTo(BrandPositioning.CORE);
        assertThat(response.descriptionEn()).isEqualTo("Saudi food");
        assertThat(response.status()).isEqualTo(BrandStatus.ACTIVE);
        verify(permissionService).require(user, "brand.manage", RequiredScope.ikalCompany(companyId));
        assertAudit("brand.created", companyId, user.userId(), brandId);
    }

    @Test
    void updatesBrandWithCompanyManagePermissionAndAuditsChange() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"), Set.of());
        Brand brand = brand(companyId, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(brandRepository.save(brand)).thenReturn(brand);

        var response = service.updateBrand(
                brandId,
                new UpdateBrandCommand(
                        "SH Hala Cloud",
                        "SH Hala Cloud AR",
                        BrandType.CLOUD,
                        BrandPositioning.PREMIUM,
                        "Cloud kitchen brand",
                        "Cloud kitchen brand AR",
                        BrandStatus.INACTIVE,
                        "seasonal maintenance"),
                user);

        assertThat(response.nameEn()).isEqualTo("SH Hala Cloud");
        assertThat(response.brandType()).isEqualTo(BrandType.CLOUD);
        assertThat(response.positioning()).isEqualTo(BrandPositioning.PREMIUM);
        assertThat(response.status()).isEqualTo(BrandStatus.INACTIVE);
        verify(permissionService, never()).require(user, "brand.manage", RequiredScope.brand(brandId));
        assertAudit("brand.updated", companyId, user.userId(), brandId);
    }

    @Test
    void getsBrandWithBrandScopeWhenCompanyReadIsAbsent() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(
                companyId,
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));
        Brand brand = brand(companyId, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.read", RequiredScope.ikalCompany(companyId)))
                .thenReturn(false);

        var response = service.getBrand(brandId, user);

        assertThat(response.id()).isEqualTo(brandId);
        verify(permissionService).require(user, "brand.read", RequiredScope.brand(brandId));
    }

    @Test
    void searchesBrandsAtCompanyScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.read"), Set.of());
        Brand brand = brand(companyId, brandId);
        when(brandRepository.searchAccessible(
                        companyId,
                        BrandType.RESTAURANT,
                        BrandPositioning.CORE,
                        BrandStatus.ACTIVE,
                        "hala"))
                .thenReturn(List.of(brand));

        var responses = service.searchBrands(
                new BrandSearchQuery(
                        companyId,
                        BrandType.RESTAURANT,
                        BrandPositioning.CORE,
                        BrandStatus.ACTIVE,
                        " hala "),
                user);

        assertThat(responses).extracting(response -> response.id()).containsExactly(brandId);
        verify(permissionService).require(user, "brand.read", RequiredScope.ikalCompany(companyId));
    }

    @Test
    void deniesCrossCompanyBrandForNonCeoBeforePermissionCheck() throws Exception {
        UUID userCompanyId = UUID.randomUUID();
        UUID otherCompanyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(userCompanyId, Set.of("brand.read"), Set.of());
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand(otherCompanyId, brandId)));

        assertThatThrownBy(() -> service.getBrand(brandId, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Brand not found");

        verify(permissionService, never()).require(any(), any(), any());
    }

    @Test
    void propagatesPermissionDenialFromPermissionService() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        Brand brand = brand(companyId, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.read", RequiredScope.ikalCompany(companyId)))
                .thenReturn(false);
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: brand.read"))
                .when(permissionService)
                .require(user, "brand.read", RequiredScope.brand(brandId));

        assertThatThrownBy(() -> service.getBrand(brandId, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: brand.read");
    }

    @Test
    void rejectsMissingBrand() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), Set.of("brand.read"), Set.of());
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getBrand(brandId, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Brand not found");
    }

    private void assertAudit(String action, UUID companyId, UUID actorUserId, UUID brandId) {
        ArgumentCaptor<AuditCommand> captor = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(captor.capture());
        AuditCommand command = captor.getValue();
        assertThat(command.action()).isEqualTo(action);
        assertThat(command.ikalCompanyId()).isEqualTo(companyId);
        assertThat(command.legalEntityId()).isNull();
        assertThat(command.actorUserId()).isEqualTo(actorUserId);
        assertThat(command.resourceType()).isEqualTo("BRAND");
        assertThat(command.resourceId()).isEqualTo(brandId);
    }

    private static Brand brand(UUID companyId, UUID brandId) throws Exception {
        Brand brand = new Brand(companyId, "SH Hala", "SH Hala AR", "SHH", BrandType.RESTAURANT);
        setId(brand, brandId);
        return brand;
    }

    private static CurrentUser user(UUID companyId, Set<String> permissions, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), companyId, "oidc-subject", permissions, scopes);
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
