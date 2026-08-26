package com.ikal.ops.kitchen.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.BrandKitchenStatus;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;
import com.ikal.ops.kitchen.dto.CreateBrandKitchenCommand;
import com.ikal.ops.kitchen.dto.CreateKitchenCommand;
import com.ikal.ops.kitchen.dto.KitchenSearchQuery;
import com.ikal.ops.kitchen.dto.UpdateBrandKitchenCommand;
import com.ikal.ops.kitchen.dto.UpdateKitchenCommand;
import com.ikal.ops.kitchen.mapper.KitchenMapper;
import com.ikal.ops.kitchen.repository.BrandKitchenRepository;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import com.ikal.ops.kitchen.repository.KitchenStationRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.repository.OutletRepository;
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
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultKitchenServiceTest {

    @Mock
    private KitchenRepository kitchenRepository;

    @Mock
    private BrandKitchenRepository brandKitchenRepository;

    @Mock
    private KitchenStationRepository stationRepository;

    @Mock
    private OutletRepository outletRepository;

    @Mock
    private BrandRepository brandRepository;

    @Mock
    private PermissionService permissionService;

    @Mock
    private AuditService auditService;

    private DefaultKitchenService service;

    @BeforeEach
    void setUp() {
        KitchenMapper mapper = Mappers.getMapper(KitchenMapper.class);
        service = new DefaultKitchenService(
                kitchenRepository,
                brandKitchenRepository,
                stationRepository,
                outletRepository,
                brandRepository,
                permissionService,
                auditService,
                mapper);
    }

    @Test
    void createsKitchenWithCompanyManagePermissionAndAuditsChange() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Outlet outlet = new Outlet(companyId, UUID.randomUUID(), "Branch", "فرع", OutletType.PHYSICAL_BRANCH);
        setId(outlet, outletId);
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));
        when(kitchenRepository.save(any(Kitchen.class))).thenAnswer(invocation -> {
            Kitchen kitchen = invocation.getArgument(0);
            setId(kitchen, kitchenId);
            return kitchen;
        });

        var response = service.createKitchen(
                new CreateKitchenCommand(
                        companyId,
                        outletId,
                        " Main Kitchen ",
                        " المطبخ الرئيسي ",
                        KitchenType.BRAND_KITCHEN,
                        2),
                user);

        assertThat(response.id()).isEqualTo(kitchenId);
        assertThat(response.outletId()).isEqualTo(outletId);
        assertThat(response.nameEn()).isEqualTo("Main Kitchen");
        assertThat(response.kitchenType()).isEqualTo(KitchenType.BRAND_KITCHEN);
        assertThat(response.capacityLevel()).isEqualTo(2);
        assertThat(response.status()).isEqualTo(KitchenStatus.ACTIVE);
        verify(permissionService).require(user, "kitchen.manage", RequiredScope.ikalCompany(companyId));
        assertAudit("kitchen.created", companyId, user.userId(), "KITCHEN", kitchenId);
    }

    @Test
    void updatesKitchenAndAuditsChange() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Kitchen kitchen = new Kitchen(companyId, UUID.randomUUID(), "Prep", "تحضير", KitchenType.PREP_KITCHEN);
        setId(kitchen, kitchenId);
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));
        when(permissionService.hasPermission(user, "kitchen.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(kitchenRepository.save(kitchen)).thenReturn(kitchen);

        var response = service.updateKitchen(
                kitchenId,
                new UpdateKitchenCommand(
                        "Cloud Prep",
                        "تحضير سحابي",
                        KitchenType.CLOUD_KITCHEN,
                        5,
                        KitchenStatus.INACTIVE,
                        "renovation"),
                user);

        assertThat(response.nameEn()).isEqualTo("Cloud Prep");
        assertThat(response.kitchenType()).isEqualTo(KitchenType.CLOUD_KITCHEN);
        assertThat(response.capacityLevel()).isEqualTo(5);
        assertThat(response.status()).isEqualTo(KitchenStatus.INACTIVE);
        verify(auditService).recordKitchenUpdated(
                companyId,
                kitchenId,
                user.userId(),
                Set.of("nameEn", "nameAr", "kitchenType", "capacityLevel", "status"));
    }

    @Test
    void noOpKitchenUpdateDoesNotCreateChangeAudit() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Kitchen kitchen = new Kitchen(
                companyId, UUID.randomUUID(), "Prep", "Arabic Name", KitchenType.PREP_KITCHEN);
        kitchen.changeCapacityLevel(2);
        setId(kitchen, kitchenId);
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));
        when(permissionService.hasPermission(user, "kitchen.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(kitchenRepository.save(kitchen)).thenReturn(kitchen);

        service.updateKitchen(
                kitchenId,
                new UpdateKitchenCommand(
                        "Prep", "Arabic Name", KitchenType.PREP_KITCHEN, 2, KitchenStatus.ACTIVE, null),
                user);

        verify(auditService, never()).recordKitchenUpdated(any(), any(), any(), any());
    }

    @Test
    void updateRejectsDeactivationWithoutReason() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Kitchen kitchen = new Kitchen(
                companyId, UUID.randomUUID(), "Prep", "تحضير", KitchenType.PREP_KITCHEN);
        setId(kitchen, kitchenId);
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));
        when(permissionService.hasPermission(user, "kitchen.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        UpdateKitchenCommand command = new UpdateKitchenCommand(
                kitchen.getNameEn(),
                kitchen.getNameAr(),
                kitchen.getKitchenType(),
                kitchen.getCapacityLevel(),
                KitchenStatus.INACTIVE,
                " ");

        assertThatThrownBy(() -> service.updateKitchen(kitchenId, command, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        verify(kitchenRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void searchKitchensRequiresReadPermission() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        when(kitchenRepository.searchAccessible(companyId, null, null, null, null)).thenReturn(List.of());

        assertThat(service.searchKitchens(new KitchenSearchQuery(companyId, null, null, null, null), user))
                .isEmpty();
        verify(permissionService).require(user, "kitchen.read", RequiredScope.ikalCompany(companyId));
    }

    @Test
    void searchProjectsCapacityAndFiltersKitchensFromOtherOutletScopes() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID allowedOutletId = UUID.randomUUID();
        UUID otherOutletId = UUID.randomUUID();
        UUID allowedKitchenId = UUID.randomUUID();
        UUID guessedKitchenId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), companyId, "oidc-subject", Set.of("kitchen.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, allowedOutletId)));
        Kitchen allowed = new Kitchen(
                companyId, allowedOutletId, "Allowed", "مسموح", KitchenType.BRAND_KITCHEN);
        allowed.changeCapacityLevel(7);
        Kitchen guessed = new Kitchen(
                companyId, otherOutletId, "Guessed", "مخمن", KitchenType.BRAND_KITCHEN);
        setId(allowed, allowedKitchenId);
        setId(guessed, guessedKitchenId);
        Outlet outlet = new Outlet(
                companyId, brandId, "Outlet", "فرع", OutletType.PHYSICAL_BRANCH);
        setId(outlet, allowedOutletId);
        Brand brand = new Brand(companyId, "Brand", "علامة", "BRAND", BrandType.RESTAURANT);
        setId(brand, brandId);
        when(kitchenRepository.searchAccessible(companyId, null, null, null, null))
                .thenReturn(List.of(allowed, guessed));
        when(outletRepository.findAccessibleById(allowedOutletId)).thenReturn(Optional.of(outlet));
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));

        var summaries = service.searchKitchens(
                new KitchenSearchQuery(companyId, null, null, null, null), user);

        assertThat(summaries).hasSize(1);
        assertThat(summaries.getFirst().id()).isEqualTo(allowedKitchenId);
        assertThat(summaries.getFirst().capacityLevel()).isEqualTo(7);
        assertThat(summaries.getFirst().brandNameEn()).isEqualTo("Brand");
    }

    @Test
    void getKitchenFallsBackToExactKitchenReadScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), companyId, "oidc-subject", Set.of("kitchen.read"),
                Set.of(ResolvedScope.of(com.ikal.ops.security.ScopeType.KITCHEN, kitchenId)));
        Kitchen kitchen = new Kitchen(companyId, outletId, "Main", "Arabic Name", KitchenType.BRAND_KITCHEN);
        setId(kitchen, kitchenId);
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));

        var response = service.getKitchen(kitchenId, user);

        assertThat(response.id()).isEqualTo(kitchenId);
    }

    @Test
    void updateKitchenDeniesMissingManageScopeBeforeMutation() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Kitchen kitchen = new Kitchen(companyId, outletId, "Main", "Arabic Name", KitchenType.BRAND_KITCHEN);
        setId(kitchen, kitchenId);
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));
        doThrow(new AccessDeniedException("Missing permission: kitchen.manage"))
                .when(permissionService)
                .require(user, "kitchen.manage", RequiredScope.kitchen(kitchenId));
        UpdateKitchenCommand command = new UpdateKitchenCommand(
                "Changed", "Changed Arabic Name", KitchenType.SHARED_KITCHEN, 4, null, null);

        assertThatThrownBy(() -> service.updateKitchen(kitchenId, command, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: kitchen.manage");

        verify(permissionService)
                .hasPermission(user, "kitchen.manage", RequiredScope.ikalCompany(companyId));
        verify(permissionService)
                .hasPermission(user, "kitchen.manage", RequiredScope.outlet(outletId));
        verify(kitchenRepository, never()).save(any(Kitchen.class));
        verify(auditService, never()).record(any(AuditCommand.class));
        assertThat(kitchen.getNameEn()).isEqualTo("Main");
    }

    @Test
    void getKitchenHidesCrossCompanyResourceBeforePermissionChecks() throws Exception {
        UUID kitchenCompanyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser otherCompanyUser = user(UUID.randomUUID());
        Kitchen kitchen = new Kitchen(
                kitchenCompanyId, UUID.randomUUID(), "Main", "Arabic Name", KitchenType.BRAND_KITCHEN);
        setId(kitchen, kitchenId);
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));

        assertThatThrownBy(() -> service.getKitchen(kitchenId, otherCompanyUser))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class)
                .hasMessage("kitchen.not_found_or_access_denied");

        verify(permissionService, never()).hasPermission(any(), any(), any());
        verify(permissionService, never()).require(any(), any(), any());
    }

    @Test
    void linksBrandToKitchenAndAuditsChange() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID linkId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Kitchen kitchen = new Kitchen(companyId, UUID.randomUUID(), "Main", "رئيسي", KitchenType.SHARED_KITCHEN);
        setId(kitchen, kitchenId);
        Brand brand = new Brand(companyId, "Brand", "علامة", "BRD", BrandType.RESTAURANT);
        setId(brand, brandId);
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));
        when(permissionService.hasPermission(user, "kitchen.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(brandId, kitchenId))
                .thenReturn(Optional.empty());
        when(brandKitchenRepository.save(any(BrandKitchen.class))).thenAnswer(invocation -> {
            BrandKitchen link = invocation.getArgument(0);
            setId(link, linkId);
            return link;
        });

        var response = service.linkBrandToKitchen(new CreateBrandKitchenCommand(brandId, kitchenId), user);

        assertThat(response.id()).isEqualTo(linkId);
        assertThat(response.brandId()).isEqualTo(brandId);
        assertThat(response.kitchenId()).isEqualTo(kitchenId);
        assertThat(response.status()).isEqualTo(BrandKitchenStatus.ACTIVE);
        assertAudit("brand_kitchen.created", companyId, user.userId(), "BRAND_KITCHEN", linkId);
    }

    @Test
    void linksDifferentBrandsToTheSameKitchen() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID firstBrandId = UUID.randomUUID();
        UUID secondBrandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Kitchen kitchen = new Kitchen(
                companyId, UUID.randomUUID(), "Shared", "Shared Arabic", KitchenType.SHARED_KITCHEN);
        setId(kitchen, kitchenId);
        Brand firstBrand = new Brand(companyId, "First", "First Arabic", "FIRST", BrandType.RESTAURANT);
        Brand secondBrand = new Brand(companyId, "Second", "Second Arabic", "SECOND", BrandType.RESTAURANT);
        setId(firstBrand, firstBrandId);
        setId(secondBrand, secondBrandId);
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));
        when(permissionService.hasPermission(user, "kitchen.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(brandRepository.findAccessibleById(firstBrandId)).thenReturn(Optional.of(firstBrand));
        when(brandRepository.findAccessibleById(secondBrandId)).thenReturn(Optional.of(secondBrand));
        when(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(firstBrandId, kitchenId))
                .thenReturn(Optional.empty());
        when(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(secondBrandId, kitchenId))
                .thenReturn(Optional.empty());
        when(brandKitchenRepository.save(any(BrandKitchen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var first = service.linkBrandToKitchen(
                new CreateBrandKitchenCommand(firstBrandId, kitchenId), user);
        var second = service.linkBrandToKitchen(
                new CreateBrandKitchenCommand(secondBrandId, kitchenId), user);

        assertThat(first.brandId()).isEqualTo(firstBrandId);
        assertThat(second.brandId()).isEqualTo(secondBrandId);
        assertThat(first.kitchenId()).isEqualTo(kitchenId);
        assertThat(second.kitchenId()).isEqualTo(kitchenId);
        verify(brandKitchenRepository, times(2)).save(any(BrandKitchen.class));
    }

    @Test
    void listsAllBrandRoutesForSharedKitchenWithReadScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID firstBrandId = UUID.randomUUID();
        UUID secondBrandId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Kitchen sharedKitchen = new Kitchen(
                companyId, UUID.randomUUID(), "Shared", "Shared Arabic", KitchenType.SHARED_KITCHEN);
        setId(sharedKitchen, kitchenId);
        BrandKitchen firstRoute = new BrandKitchen(firstBrandId, kitchenId);
        BrandKitchen secondRoute = new BrandKitchen(secondBrandId, kitchenId);
        setId(firstRoute, UUID.randomUUID());
        setId(secondRoute, UUID.randomUUID());
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(sharedKitchen));
        when(brandKitchenRepository.searchAccessible(null, kitchenId, null))
                .thenReturn(List.of(firstRoute, secondRoute));

        var routes = service.listBrandKitchens(null, kitchenId, user);

        assertThat(routes)
                .extracting(response -> response.brandId())
                .containsExactly(firstBrandId, secondBrandId);
        assertThat(routes)
                .allSatisfy(response -> {
                    assertThat(response.kitchenId()).isEqualTo(kitchenId);
                    assertThat(response.status()).isEqualTo(BrandKitchenStatus.ACTIVE);
                });
        verify(brandKitchenRepository).searchAccessible(null, kitchenId, null);
    }

    @Test
    void linksOneBrandToDifferentKitchens() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID firstKitchenId = UUID.randomUUID();
        UUID secondKitchenId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Brand brand = new Brand(companyId, "Brand", "Brand Arabic", "BRAND", BrandType.RESTAURANT);
        setId(brand, brandId);
        Kitchen firstKitchen = new Kitchen(
                companyId, UUID.randomUUID(), "Primary", "Primary Arabic", KitchenType.BRAND_KITCHEN);
        Kitchen secondKitchen = new Kitchen(
                companyId, UUID.randomUUID(), "Overflow", "Overflow Arabic", KitchenType.SHARED_KITCHEN);
        setId(firstKitchen, firstKitchenId);
        setId(secondKitchen, secondKitchenId);
        when(kitchenRepository.findAccessibleById(firstKitchenId)).thenReturn(Optional.of(firstKitchen));
        when(kitchenRepository.findAccessibleById(secondKitchenId)).thenReturn(Optional.of(secondKitchen));
        when(permissionService.hasPermission(user, "kitchen.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(brandId, firstKitchenId))
                .thenReturn(Optional.empty());
        when(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(brandId, secondKitchenId))
                .thenReturn(Optional.empty());
        when(brandKitchenRepository.save(any(BrandKitchen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var first = service.linkBrandToKitchen(
                new CreateBrandKitchenCommand(brandId, firstKitchenId), user);
        var second = service.linkBrandToKitchen(
                new CreateBrandKitchenCommand(brandId, secondKitchenId), user);

        assertThat(first.brandId()).isEqualTo(brandId);
        assertThat(second.brandId()).isEqualTo(brandId);
        assertThat(first.kitchenId()).isEqualTo(firstKitchenId);
        assertThat(second.kitchenId()).isEqualTo(secondKitchenId);
        verify(brandKitchenRepository, times(2)).save(any(BrandKitchen.class));
    }

    @Test
    void updateBrandKitchenDeactivatesLink() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID linkId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Kitchen kitchen = new Kitchen(companyId, UUID.randomUUID(), "Main", "رئيسي", KitchenType.BRAND_KITCHEN);
        setId(kitchen, kitchenId);
        BrandKitchen link = new BrandKitchen(UUID.randomUUID(), kitchenId);
        setId(link, linkId);
        when(brandKitchenRepository.findAccessibleById(linkId)).thenReturn(Optional.of(link));
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));
        when(permissionService.hasPermission(user, "kitchen.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(brandKitchenRepository.save(link)).thenReturn(link);

        var response = service.updateBrandKitchen(
                linkId,
                new UpdateBrandKitchenCommand(BrandKitchenStatus.INACTIVE, "paused"),
                user);

        assertThat(response.status()).isEqualTo(BrandKitchenStatus.INACTIVE);
        assertAudit("brand_kitchen.updated", companyId, user.userId(), "BRAND_KITCHEN", linkId);
    }

    @Test
    void updateBrandKitchenRejectsMissingStatusWithoutPersistenceOrAudit() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID linkId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Kitchen kitchen = new Kitchen(
                companyId, UUID.randomUUID(), "Main", "Arabic Name", KitchenType.BRAND_KITCHEN);
        setId(kitchen, kitchenId);
        BrandKitchen link = new BrandKitchen(UUID.randomUUID(), kitchenId);
        setId(link, linkId);
        when(brandKitchenRepository.findAccessibleById(linkId)).thenReturn(Optional.of(link));
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));
        when(permissionService.hasPermission(user, "kitchen.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);

        assertThatThrownBy(() -> service.updateBrandKitchen(
                        linkId, new UpdateBrandKitchenCommand(null, null), user))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("target status is required");

        verify(brandKitchenRepository, never()).save(any(BrandKitchen.class));
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void createRejectsUnknownOutlet() {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createKitchen(
                        new CreateKitchenCommand(
                                companyId,
                                outletId,
                                "Kitchen",
                                "مطبخ",
                                KitchenType.BRAND_KITCHEN,
                                null),
                        user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Outlet not found");
    }

    @Test
    void linkRejectsDuplicateBrandKitchen() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        Kitchen kitchen = new Kitchen(companyId, UUID.randomUUID(), "Main", "رئيسي", KitchenType.BRAND_KITCHEN);
        setId(kitchen, kitchenId);
        Brand brand = new Brand(companyId, "Brand", "علامة", "BRD", BrandType.RESTAURANT);
        setId(brand, brandId);
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.of(kitchen));
        when(permissionService.hasPermission(user, "kitchen.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(brandId, kitchenId))
                .thenReturn(Optional.of(new BrandKitchen(brandId, kitchenId)));

        assertThatThrownBy(() -> service.linkBrandToKitchen(new CreateBrandKitchenCommand(brandId, kitchenId), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Brand kitchen link already exists");
    }

    private void assertAudit(
            String action, UUID companyId, UUID actorUserId, String resourceType, UUID resourceId) {
        ArgumentCaptor<AuditCommand> captor = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(captor.capture());
        AuditCommand command = captor.getValue();
        assertThat(command.action()).isEqualTo(action);
        assertThat(command.ikalCompanyId()).isEqualTo(companyId);
        assertThat(command.actorUserId()).isEqualTo(actorUserId);
        assertThat(command.resourceType()).isEqualTo(resourceType);
        assertThat(command.resourceId()).isEqualTo(resourceId);
    }

    private static CurrentUser user(UUID companyId) {
        return new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "oidc-subject",
                Set.of("kitchen.manage", "kitchen.read"),
                Set.of(ResolvedScope.of(com.ikal.ops.security.ScopeType.IKAL_COMPANY, companyId)));
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
