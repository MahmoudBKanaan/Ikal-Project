package com.ikal.ops.outlet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.domain.OutletOperatingHour;
import com.ikal.ops.outlet.dto.CreateOutletCommand;
import com.ikal.ops.outlet.dto.OutletSearchQuery;
import com.ikal.ops.outlet.dto.UpdateOutletCommand;
import com.ikal.ops.outlet.mapper.OutletMapper;
import com.ikal.ops.outlet.repository.OutletHourExceptionRepository;
import com.ikal.ops.outlet.repository.OutletOperatingHourRepository;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.outlet.repository.OutletServiceAreaRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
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
class DefaultOutletServiceTest {

    @Mock
    private OutletRepository outletRepository;

    @Mock
    private BrandRepository brandRepository;

    @Mock
    private LegalEntityRepository legalEntityRepository;

    @Mock
    private OutletOperatingHourRepository hourRepository;

    @Mock
    private OutletHourExceptionRepository exceptionRepository;

    @Mock
    private OutletServiceAreaRepository serviceAreaRepository;

    @Mock
    private PermissionService permissionService;

    @Mock
    private AuditService auditService;

    private DefaultOutletService service;

    @BeforeEach
    void setUp() {
        OutletMapper mapper = Mappers.getMapper(OutletMapper.class);
        service = new DefaultOutletService(
                outletRepository,
                brandRepository,
                legalEntityRepository,
                hourRepository,
                exceptionRepository,
                serviceAreaRepository,
                permissionService,
                auditService,
                mapper);
    }

    @Test
    void createsOutletWithCompanyManagePermissionAndAuditsChange() throws Exception {
        // Ensure an outlet can exist without legal entity data (null legalEntityId).
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("outlet.manage"), Set.of());
        Brand brand = new Brand(companyId, "Brand", "علامة", "BRD", BrandType.RESTAURANT);
        setId(brand, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(outletRepository.save(any(Outlet.class))).thenAnswer(invocation -> {
            Outlet outlet = invocation.getArgument(0);
            setId(outlet, outletId);
            return outlet;
        });

        var response = service.createOutlet(
                new CreateOutletCommand(
                        companyId,
                        brandId,
                        null,
                        " Abha Branch ",
                        " فرع أبها ",
                        OutletType.PHYSICAL_BRANCH,
                        " Abha ",
                        " Main ",
                        " رئيسي ",
                        new BigDecimal("18.2"),
                        new BigDecimal("42.5")),
                user);

        assertThat(response.id()).isEqualTo(outletId);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.brandId()).isEqualTo(brandId);
        assertThat(response.legalEntityId()).isNull();
        assertThat(response.nameEn()).isEqualTo("Abha Branch");
        assertThat(response.outletType()).isEqualTo(OutletType.PHYSICAL_BRANCH);
        assertThat(response.city()).isEqualTo("Abha");
        assertThat(response.status()).isEqualTo(OutletStatus.ACTIVE);
        ArgumentCaptor<Outlet> savedOutlet = ArgumentCaptor.forClass(Outlet.class);
        verify(outletRepository).save(savedOutlet.capture());
        assertThat(savedOutlet.getValue().isDefaultOutlet()).isTrue();
        verify(permissionService).require(user, "outlet.manage", RequiredScope.ikalCompany(companyId));
        verify(legalEntityRepository, never()).findAccessibleById(any());
        assertAudit("outlet.created", companyId, null, brandId, user.userId(), outletId);
    }

    @Test
    void createsOutletWithOptionalLegalEntityId() throws Exception {
        // Add nullable legal_entity_id to outlets.
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("outlet.manage"), Set.of());
        Brand brand = new Brand(companyId, "Brand", "علامة", "BRD", BrandType.RESTAURANT);
        setId(brand, brandId);
        LegalEntity legalEntity = new LegalEntity(companyId, "LE EN", "LE AR", "CR-OUTLET");
        setId(legalEntity, legalEntityId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(legalEntityRepository.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(outletRepository.save(any(Outlet.class))).thenAnswer(invocation -> {
            Outlet outlet = invocation.getArgument(0);
            setId(outlet, outletId);
            return outlet;
        });

        var response = service.createOutlet(
                new CreateOutletCommand(
                        companyId,
                        brandId,
                        legalEntityId,
                        "Branch With LE",
                        "فرع",
                        OutletType.PHYSICAL_BRANCH,
                        "Abha",
                        null,
                        null,
                        null,
                        null),
                user);

        assertThat(response.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(response.brandId()).isEqualTo(brandId);
        verify(legalEntityRepository).findAccessibleById(legalEntityId);
        assertAudit("outlet.created", companyId, legalEntityId, brandId, user.userId(), outletId);
    }

    @Test
    void updatesOutletWithCompanyManagePermissionAndAuditsChange() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("outlet.manage"), Set.of());
        Outlet outlet = new Outlet(companyId, brandId, "Branch", "فرع", OutletType.PHYSICAL_BRANCH);
        setId(outlet, outletId);
        LegalEntity legalEntity = new LegalEntity(companyId, "LE EN", "LE AR", "CR-OUTLET-U");
        setId(legalEntity, legalEntityId);
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));
        when(legalEntityRepository.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(permissionService.hasPermission(user, "outlet.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(outletRepository.save(outlet)).thenReturn(outlet);

        var response = service.updateOutlet(
                outletId,
                new UpdateOutletCommand(
                        "Drive",
                        "درايف",
                        OutletType.DRIVE_THROUGH,
                        legalEntityId,
                        false,
                        "Abha",
                        "Rd",
                        "طريق",
                        null,
                        null,
                        OutletStatus.INACTIVE,
                        "renovation",
                        null),
                user);

        assertThat(response.nameEn()).isEqualTo("Drive");
        assertThat(response.outletType()).isEqualTo(OutletType.DRIVE_THROUGH);
        assertThat(response.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(response.status()).isEqualTo(OutletStatus.INACTIVE);
        verify(permissionService).hasPermission(user, "outlet.manage", RequiredScope.ikalCompany(companyId));
        verify(auditService).recordOutletUpdated(
                companyId,
                legalEntityId,
                brandId,
                outletId,
                user.userId(),
                Set.of(
                        "legalEntityId",
                        "nameEn",
                        "nameAr",
                        "outletType",
                        "city",
                        "addressEn",
                        "addressAr",
                        "status"));
    }

    @Test
    void updateRejectsDeactivationWithoutReason() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("outlet.manage"), Set.of());
        Outlet outlet = new Outlet(companyId, brandId, "Branch", "فرع", OutletType.PHYSICAL_BRANCH);
        setId(outlet, outletId);
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));
        when(permissionService.hasPermission(user, "outlet.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        UpdateOutletCommand command = new UpdateOutletCommand(
                outlet.getNameEn(),
                outlet.getNameAr(),
                outlet.getOutletType(),
                null,
                false,
                null,
                null,
                null,
                null,
                null,
                OutletStatus.INACTIVE,
                " ",
                null);

        assertThatThrownBy(() -> service.updateOutlet(outletId, command, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        verify(outletRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void updateRejectsDeactivationOfTheDefaultOutlet() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("outlet.manage"), Set.of());
        Outlet outlet = new Outlet(companyId, brandId, "Default Branch", "الفرع الافتراضي", OutletType.PHYSICAL_BRANCH);
        outlet.makeDefault();
        setId(outlet, outletId);
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));
        when(permissionService.hasPermission(user, "outlet.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        UpdateOutletCommand command = new UpdateOutletCommand(
                outlet.getNameEn(), outlet.getNameAr(), outlet.getOutletType(), null, false,
                null, null, null, null, null, OutletStatus.INACTIVE, "renovation", null);

        assertThatThrownBy(() -> service.updateOutlet(outletId, command, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("The default outlet must remain active");
        verify(outletRepository, never()).save(any());
    }

    @Test
    void getsOutletWithBrandScopeReadPermission() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(
                companyId,
                Set.of("outlet.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));
        Outlet outlet = new Outlet(companyId, brandId, "Branch", "فرع", OutletType.PHYSICAL_BRANCH);
        setId(outlet, outletId);
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));
        var response = service.getOutlet(outletId, user);

        assertThat(response.id()).isEqualTo(outletId);
        assertThat(response.brandId()).isEqualTo(brandId);
    }

    @Test
    void searchOutletsRequiresCompanyReadPermission() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("outlet.read"), Set.of());
        when(outletRepository.searchAccessible(companyId, null, null, null, null, null, null)).thenReturn(List.of());

        assertThat(service.searchOutlets(new OutletSearchQuery(companyId, null, null, null, null, null, null), user))
                .isEmpty();
        verify(permissionService).require(user, "outlet.read", RequiredScope.ikalCompany(companyId));
    }

    @Test
    void searchProjectsHoursAndFiltersGuessedCrossOutletIds() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID allowedOutletId = UUID.randomUUID();
        UUID guessedOutletId = UUID.randomUUID();
        CurrentUser user = user(
                companyId,
                Set.of("outlet.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, allowedOutletId)));
        Brand brand = new Brand(companyId, "Brand", "علامة", "BRAND", BrandType.RESTAURANT);
        setId(brand, brandId);
        Outlet allowed = new Outlet(companyId, brandId, "Allowed", "مسموح", OutletType.PHYSICAL_BRANCH);
        Outlet guessed = new Outlet(companyId, brandId, "Guessed", "مخمن", OutletType.PHYSICAL_BRANCH);
        setId(allowed, allowedOutletId);
        setId(guessed, guessedOutletId);
        OutletOperatingHour sunday = new OutletOperatingHour(
                allowedOutletId, DayOfWeek.SUNDAY, false, LocalTime.of(8, 0), LocalTime.of(22, 0));
        when(outletRepository.searchAccessible(companyId, null, null, null, null, null, null))
                .thenReturn(List.of(allowed, guessed));
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(hourRepository.findAccessibleByOutletId(allowedOutletId)).thenReturn(List.of(sunday));
        when(exceptionRepository.findAccessibleByOutletId(allowedOutletId)).thenReturn(List.of());

        var summaries = service.searchOutlets(
                new OutletSearchQuery(companyId, null, null, null, null, null, null), user);

        assertThat(summaries).hasSize(1);
        assertThat(summaries.getFirst().id()).isEqualTo(allowedOutletId);
        assertThat(summaries.getFirst().brandNameEn()).isEqualTo("Brand");
        assertThat(summaries.getFirst().weeklyHours()).hasSize(1);
    }

    @Test
    void createRejectsUnknownBrandForCompany() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("outlet.manage"), Set.of());
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createOutlet(
                        new CreateOutletCommand(
                                companyId,
                                brandId,
                                null,
                                "Branch",
                                "فرع",
                                OutletType.PHYSICAL_BRANCH,
                                null,
                                null,
                                null,
                                null,
                                null),
                        user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Brand not found");
    }

    @Test
    void deniesCreateWithoutCompanyManagePermission() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: outlet.manage"))
                .when(permissionService)
                .require(user, "outlet.manage", RequiredScope.ikalCompany(companyId));
        CreateOutletCommand command = new CreateOutletCommand(
                companyId,
                brandId,
                null,
                "Branch",
                "فرع",
                OutletType.PHYSICAL_BRANCH,
                null,
                null,
                null,
                null,
                null);

        assertThatThrownBy(() -> service.createOutlet(command, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: outlet.manage");
        verify(brandRepository, never()).findAccessibleById(any());
        verify(outletRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void deniesUpdateWithoutCompanyBrandOrOutletManagePermission() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        Outlet outlet = new Outlet(companyId, brandId, "Branch", "فرع", OutletType.PHYSICAL_BRANCH);
        setId(outlet, outletId);
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));
        when(permissionService.hasPermission(user, "outlet.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(false);
        when(permissionService.hasPermission(user, "outlet.manage", RequiredScope.brand(brandId)))
                .thenReturn(false);
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: outlet.manage"))
                .when(permissionService)
                .require(user, "outlet.manage", RequiredScope.outlet(outletId));
        UpdateOutletCommand command = new UpdateOutletCommand(
                outlet.getNameEn(),
                outlet.getNameAr(),
                outlet.getOutletType(),
                null,
                false,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null);

        assertThatThrownBy(() -> service.updateOutlet(outletId, command, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: outlet.manage");
        verify(outletRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void deniesSearchWithoutCompanyReadPermission() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: outlet.read"))
                .when(permissionService)
                .require(user, "outlet.read", RequiredScope.ikalCompany(companyId));

        OutletSearchQuery query = new OutletSearchQuery(companyId, null, null, null, null, null, null);

        assertThatThrownBy(() -> service.searchOutlets(query, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: outlet.read");
        verify(outletRepository, never()).searchAccessible(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void deniesGetWithoutCompanyBrandOrOutletReadPermission() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        Outlet outlet = new Outlet(companyId, brandId, "Branch", "فرع", OutletType.PHYSICAL_BRANCH);
        setId(outlet, outletId);
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));
        assertThatThrownBy(() -> service.getOutlet(outletId, user))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class)
                .hasMessage("outlet.not_found_or_access_denied");
    }

    @Test
    void deniesCrossCompanyOutletBeforePermissionChecks() throws Exception {
        UUID userCompanyId = UUID.randomUUID();
        UUID otherCompanyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(userCompanyId, Set.of("outlet.read"), Set.of());
        Outlet outlet = new Outlet(
                otherCompanyId, UUID.randomUUID(), "Other Branch", "فرع آخر", OutletType.PHYSICAL_BRANCH);
        setId(outlet, outletId);
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));

        assertThatThrownBy(() -> service.getOutlet(outletId, user))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class)
                .hasMessage("outlet.not_found_or_access_denied");
        verify(permissionService, never()).require(any(), any(), any());
    }

    private void assertAudit(
            String action,
            UUID companyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            UUID resourceId) {
        ArgumentCaptor<AuditCommand> captor = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(captor.capture());
        AuditCommand command = captor.getValue();
        assertThat(command.action()).isEqualTo(action);
        assertThat(command.ikalCompanyId()).isEqualTo(companyId);
        assertThat(command.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(command.brandId()).isEqualTo(brandId);
        assertThat(command.actorUserId()).isEqualTo(actorUserId);
        assertThat(command.resourceType()).isEqualTo("OUTLET");
        assertThat(command.resourceId()).isEqualTo(resourceId);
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
