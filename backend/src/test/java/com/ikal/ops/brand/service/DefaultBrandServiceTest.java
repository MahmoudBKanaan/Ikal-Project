package com.ikal.ops.brand.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.dto.BrandSearchQuery;
import com.ikal.ops.brand.dto.CreateBrandCommand;
import com.ikal.ops.brand.dto.UpdateBrandCommand;
import com.ikal.ops.brand.mapper.BrandMapper;
import com.ikal.ops.brand.repository.BrandDestinationRepository;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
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
    private BrandDestinationRepository destinationRepository;

    @Mock
    private LegalEntityRepository legalEntityRepository;

    @Mock
    private PermissionService permissionService;

    @Mock
    private AuditService auditService;

    private DefaultBrandService service;

    @BeforeEach
    void setUp() {
        BrandMapper mapper = Mappers.getMapper(BrandMapper.class);
        service = new DefaultBrandService(
                brandRepository,
                destinationRepository,
                legalEntityRepository,
                permissionService,
                auditService,
                mapper);
    }

    @Test
    void createsBrandWithCompanyManagePermissionAndAuditsChange() throws Exception {
        // Ensure a brand can exist without legal entity data (null legalEntityId).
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
                        " Saudi food AR ",
                        null),
                user);

        assertThat(response.id()).isEqualTo(brandId);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.legalEntityId()).isNull();
        assertThat(response.nameEn()).isEqualTo("SH Hala");
        assertThat(response.brandCode()).isEqualTo("SHH");
        assertThat(response.brandType()).isEqualTo(BrandType.RESTAURANT);
        assertThat(response.positioning()).isEqualTo(BrandPositioning.CORE);
        assertThat(response.descriptionEn()).isEqualTo("Saudi food");
        assertThat(response.status()).isEqualTo(BrandStatus.ACTIVE);
        verify(permissionService).require(user, "brand.manage", RequiredScope.ikalCompany(companyId));
        verify(legalEntityRepository, never()).findAccessibleById(any());
        assertAudit("brand.created", companyId, user.userId(), brandId, null);
    }

    @Test
    void createsBrandWithOptionalLegalEntityId() throws Exception {
        // Ensure Brand can link to a legal entity when needed.
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"), Set.of());
        LegalEntity legalEntity = new LegalEntity(companyId, "LE EN", "LE AR", "CR-BRAND");
        setId(legalEntity, legalEntityId);
        when(legalEntityRepository.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(brandRepository.save(any(Brand.class))).thenAnswer(invocation -> {
            Brand brand = invocation.getArgument(0);
            setId(brand, brandId);
            return brand;
        });

        var response = service.createBrand(
                new CreateBrandCommand(
                        companyId,
                        "CheesyPal",
                        "تشيزي بال",
                        "CHEESYPAL",
                        BrandType.RESTAURANT,
                        BrandPositioning.CORE,
                        null,
                        null,
                        legalEntityId),
                user);

        assertThat(response.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(response.brandCode()).isEqualTo("CHEESYPAL");
        verify(legalEntityRepository).findAccessibleById(legalEntityId);
        assertAudit("brand.created", companyId, user.userId(), brandId, legalEntityId);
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
                        "seasonal maintenance",
                        null,
                        false),
                user);

        assertThat(response.nameEn()).isEqualTo("SH Hala Cloud");
        assertThat(response.brandType()).isEqualTo(BrandType.CLOUD);
        assertThat(response.positioning()).isEqualTo(BrandPositioning.PREMIUM);
        assertThat(response.status()).isEqualTo(BrandStatus.INACTIVE);
        verify(permissionService, never()).require(user, "brand.manage", RequiredScope.brand(brandId));
        verify(auditService).recordBrandUpdated(
                companyId,
                null,
                brandId,
                user.userId(),
                Set.of(
                        "nameEn",
                        "nameAr",
                        "brandType",
                        "positioning",
                        "descriptionEn",
                        "descriptionAr",
                        "status"));
    }

    @Test
    void updateRejectsDeactivationWithoutReason() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"), Set.of());
        Brand brand = brand(companyId, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);

        UpdateBrandCommand command = new UpdateBrandCommand(
                brand.getNameEn(),
                brand.getNameAr(),
                brand.getBrandType(),
                brand.getPositioning(),
                brand.getDescriptionEn(),
                brand.getDescriptionAr(),
                BrandStatus.INACTIVE,
                " ",
                null,
                false);

        assertThatThrownBy(() -> service.updateBrand(brandId, command, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        verify(brandRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void activatesInactiveBrandWithManagePermissionAndAuditsTransition() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"), Set.of());
        Brand brand = brand(companyId, brandId);
        brand.deactivate("temporary closure");
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(brandRepository.save(brand)).thenReturn(brand);

        var response = service.activateBrand(brandId, user);

        assertThat(response.status()).isEqualTo(BrandStatus.ACTIVE);
        verify(brandRepository).save(brand);
        assertAudit("brand.activated", companyId, user.userId(), brandId, null);
    }

    @Test
    void activatingAlreadyActiveBrandIsIdempotent() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"), Set.of());
        Brand brand = brand(companyId, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);

        var response = service.activateBrand(brandId, user);

        assertThat(response.status()).isEqualTo(BrandStatus.ACTIVE);
        verify(brandRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void deactivatesActiveBrandWithReasonAndAuditsTransition() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"), Set.of());
        Brand brand = brand(companyId, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(brandRepository.save(brand)).thenReturn(brand);

        var response = service.deactivateBrand(brandId, "temporary closure", user);

        assertThat(response.status()).isEqualTo(BrandStatus.INACTIVE);
        verify(brandRepository).save(brand);
        assertAudit("brand.deactivated", companyId, user.userId(), brandId, null);
    }

    @Test
    void deactivationRequiresReasonAndDoesNotPersistInvalidTransition() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"), Set.of());
        Brand brand = brand(companyId, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);

        assertThatThrownBy(() -> service.deactivateBrand(brandId, " ", user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        verify(brandRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void deactivatingAlreadyInactiveBrandIsIdempotent() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"), Set.of());
        Brand brand = brand(companyId, brandId);
        brand.deactivate("temporary closure");
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);

        var response = service.deactivateBrand(brandId, "still closed", user);

        assertThat(response.status()).isEqualTo(BrandStatus.INACTIVE);
        verify(brandRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void updatesBrandToLinkLegalEntityWhenNeeded() throws Exception {
        // Ensure Brand can link to a legal entity when needed (update path).
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"), Set.of());
        Brand brand = brand(companyId, brandId);
        LegalEntity legalEntity = new LegalEntity(companyId, "LE EN", "LE AR", "CR-LINK");
        setId(legalEntity, legalEntityId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(legalEntityRepository.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(permissionService.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(brandRepository.save(brand)).thenReturn(brand);

        var response = service.updateBrand(
                brandId,
                new UpdateBrandCommand(
                        brand.getNameEn(),
                        brand.getNameAr(),
                        brand.getBrandType(),
                        brand.getPositioning(),
                        brand.getDescriptionEn(),
                        brand.getDescriptionAr(),
                        BrandStatus.ACTIVE,
                        null,
                        legalEntityId,
                        false),
                user);

        assertThat(response.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(brand.isLinkedToLegalEntity()).isTrue();
        verify(legalEntityRepository).findAccessibleById(legalEntityId);
        verify(auditService).recordBrandUpdated(
                companyId, legalEntityId, brandId, user.userId(), Set.of("legalEntityId"));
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
        var response = service.getBrand(brandId, user);

        assertThat(response.id()).isEqualTo(brandId);
    }

    @Test
    void searchesBrandsAtCompanyScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
        Brand brand = brand(companyId, brandId);
        when(brandRepository.searchAccessible(
                        companyId,
                        null,
                        BrandType.RESTAURANT,
                        BrandPositioning.CORE,
                        BrandStatus.ACTIVE,
                        "hala"))
                .thenReturn(List.of(brand));

        var responses = service.searchBrands(
                new BrandSearchQuery(
                        companyId,
                        null,
                        BrandType.RESTAURANT,
                        BrandPositioning.CORE,
                        BrandStatus.ACTIVE,
                        " hala "),
                user);

        assertThat(responses).extracting(response -> response.id()).containsExactly(brandId);
        verify(permissionService).require(user, "brand.read", RequiredScope.ikalCompany(companyId));
    }

    @Test
    void searchesBrandsByLegalEntityId_supportsMultipleBrandsPerLegalEntity() throws Exception {
        // Ensure one legal entity can own multiple brands.
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
        Brand first = brand(companyId, firstId);
        first.assignLegalEntity(legalEntityId);
        Brand second = brand(companyId, secondId);
        second.assignLegalEntity(legalEntityId);
        when(brandRepository.searchAccessible(companyId, legalEntityId, null, null, null, null))
                .thenReturn(List.of(first, second));

        var responses = service.searchBrands(
                new BrandSearchQuery(companyId, legalEntityId, null, null, null, null), user);

        assertThat(responses).extracting(response -> response.id()).containsExactly(firstId, secondId);
        assertThat(responses).allMatch(response -> legalEntityId.equals(response.legalEntityId()));
        verify(permissionService).require(user, "brand.read", RequiredScope.ikalCompany(companyId));
    }

    @Test
    void limitsSingleAndMultiBrandUsersAndConcealsRevokedOrGuessedBrands() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        UUID guessedId = UUID.randomUUID();
        Brand first = brand(companyId, firstId);
        Brand second = brand(companyId, secondId);
        Brand guessed = brand(companyId, guessedId);
        when(brandRepository.searchAccessible(companyId, null, null, null, null, null))
                .thenReturn(List.of(first, second, guessed));
        when(brandRepository.findAccessibleById(guessedId)).thenReturn(Optional.of(guessed));

        CurrentUser single = user(companyId, Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, firstId)));
        CurrentUser multi = user(companyId, Set.of("brand.read"), Set.of(
                ResolvedScope.of(ScopeType.BRAND, firstId),
                ResolvedScope.of(ScopeType.BRAND, secondId)));
        BrandSearchQuery query = new BrandSearchQuery(companyId, null, null, null, null, null);

        assertThat(service.searchBrands(query, single)).extracting(response -> response.id())
                .containsExactly(firstId);
        assertThat(service.searchBrands(query, multi)).extracting(response -> response.id())
                .containsExactly(firstId, secondId);
        assertThatThrownBy(() -> service.getBrand(guessedId, multi))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class);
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
        assertThatThrownBy(() -> service.getBrand(brandId, user))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class);
    }

    @Test
    void deniesSearchWithoutCompanyReadPermission() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: brand.read"))
                .when(permissionService)
                .require(user, "brand.read", RequiredScope.ikalCompany(companyId));

        BrandSearchQuery query = new BrandSearchQuery(companyId, null, null, null, null, null);

        assertThatThrownBy(() -> service.searchBrands(query, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: brand.read");
        verify(brandRepository, never()).searchAccessible(any(), any(), any(), any(), any(), any());
    }

    @Test
    void deniesCreateWithoutCompanyManagePermission() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: brand.manage"))
                .when(permissionService)
                .require(user, "brand.manage", RequiredScope.ikalCompany(companyId));
        CreateBrandCommand command = new CreateBrandCommand(
                companyId,
                "SHabab",
                "شباب",
                "SHABAB",
                BrandType.GENERAL_RESTAURANT,
                BrandPositioning.CORE,
                null,
                null,
                null);

        assertThatThrownBy(() -> service.createBrand(command, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: brand.manage");
        verify(brandRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void deniesUpdateWithoutCompanyOrBrandManagePermission() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        Brand brand = brand(companyId, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(false);
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: brand.manage"))
                .when(permissionService)
                .require(user, "brand.manage", RequiredScope.brand(brandId));
        UpdateBrandCommand command = new UpdateBrandCommand(
                brand.getNameEn(),
                brand.getNameAr(),
                brand.getBrandType(),
                brand.getPositioning(),
                null,
                null,
                null,
                null,
                null,
                false);

        assertThatThrownBy(() -> service.updateBrand(brandId, command, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: brand.manage");
        verify(brandRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void deniesActivateAndDeactivateWithoutBrandManagePermission() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        Brand brand = brand(companyId, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissionService.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(false);
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: brand.manage"))
                .when(permissionService)
                .require(user, "brand.manage", RequiredScope.brand(brandId));

        assertThatThrownBy(() -> service.activateBrand(brandId, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: brand.manage");
        assertThatThrownBy(() -> service.deactivateBrand(brandId, "closure", user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: brand.manage");
        verify(brandRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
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

    private void assertAudit(
            String action, UUID companyId, UUID actorUserId, UUID brandId, UUID legalEntityId) {
        ArgumentCaptor<AuditCommand> captor = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(captor.capture());
        AuditCommand command = captor.getValue();
        assertThat(command.action()).isEqualTo(action);
        assertThat(command.ikalCompanyId()).isEqualTo(companyId);
        assertThat(command.legalEntityId()).isEqualTo(legalEntityId);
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
