package com.ikal.ops.menu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.menu.domain.BranchAvailability;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.dto.BranchAvailabilityResponse;
import com.ikal.ops.menu.dto.SetBranchAvailabilityCommand;
import com.ikal.ops.menu.mapper.BranchAvailabilityMapper;
import com.ikal.ops.menu.repository.BranchAvailabilityRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenType;
import com.ikal.ops.kitchen.repository.KitchenRepository;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultAvailabilityServiceTest {
    @Mock private BranchAvailabilityRepository availabilityRepository;
    @Mock private MenuItemRepository itemRepository;
    @Mock private OutletRepository outletRepository;
    @Mock private KitchenRepository kitchenRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private BranchAvailabilityMapper mapper;

    private DefaultAvailabilityService service;
    private UUID companyId;
    private UUID brandId;
    private MenuItem item;
    private Outlet outlet;
    private Kitchen kitchen;
    private CurrentUser user;

    @BeforeEach
    void setUp() throws Exception {
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        item = new MenuItem(
                companyId, brandId, UUID.randomUUID(), UUID.randomUUID(), null,
                "Kabsa", "\u0643\u0628\u0633\u0629", "Traditional meal", "\u0648\u062c\u0628\u0629 \u062a\u0642\u0644\u064a\u062f\u064a\u0629",
                null, 20, null);
        outlet = new Outlet(
                companyId, brandId, "Abha Branch", "\u0641\u0631\u0639 \u0623\u0628\u0647\u0627", OutletType.PHYSICAL_BRANCH);
        setId(item, UUID.randomUUID());
        setId(outlet, UUID.randomUUID());
        kitchen = new Kitchen(
                companyId, outlet.getId(), "Main Kitchen", "المطبخ الرئيسي",
                "GENERAL", KitchenType.BRAND_KITCHEN);
        setId(kitchen, UUID.randomUUID());
        user = new CurrentUser(
                UUID.randomUUID(), companyId, "availability-manager",
                Set.of("menu.read", "menu.availability.manage"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        service = new DefaultAvailabilityService(
                availabilityRepository, itemRepository, outletRepository, kitchenRepository,
                permissionService, auditService, mapper);
    }

    @Test
    void createsBilingualUnavailableOverrideWithPermissionAndAudit() {
        stubOwnership();
        when(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(
                item.getId(), outlet.getId())).thenReturn(Optional.empty());
        when(availabilityRepository.save(any(BranchAvailability.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.setAvailability(new SetBranchAvailabilityCommand(
                item.getId(), outlet.getId(), null, false,
                "Sold out", "\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646"), user);

        ArgumentCaptor<BranchAvailability> captor =
                ArgumentCaptor.forClass(BranchAvailability.class);
        verify(availabilityRepository).save(captor.capture());
        assertThat(captor.getValue().isAvailable()).isFalse();
        assertThat(captor.getValue().getUnavailableReasonEn()).isEqualTo("Sold out");
        assertThat(captor.getValue().getUnavailableReasonAr())
                .isEqualTo("\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646");
        verify(permissionService).require(user, "menu.availability.manage", RequiredScope.brand(brandId));
        verify(auditService).recordMenuAvailabilityChanged(
                companyId, brandId, user.userId(), captor.getValue().getId(),
                item.getId(), outlet.getId(), null, false, false);
    }

    @Test
    void skipsPersistenceAndAuditWhenStateIsUnchanged() throws Exception {
        BranchAvailability existing = availability(false);
        stubOwnership();
        when(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(
                item.getId(), outlet.getId())).thenReturn(Optional.of(existing));

        service.setAvailability(new SetBranchAvailabilityCommand(
                item.getId(), outlet.getId(), null, false,
                " Sold out ", " \u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646 "), user);

        verify(availabilityRepository, never()).save(any());
        verify(auditService, never()).recordMenuAvailabilityChanged(
                any(), any(), any(), any(), any(), any(), any(), anyBoolean(), anyBoolean());
    }

    @Test
    void auditsReasonOnlyChangeWithoutRecordingReasonContents() throws Exception {
        BranchAvailability existing = availability(false);
        stubOwnership();
        when(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(
                item.getId(), outlet.getId())).thenReturn(Optional.of(existing));
        when(availabilityRepository.save(existing)).thenReturn(existing);

        service.setAvailability(new SetBranchAvailabilityCommand(
                item.getId(), outlet.getId(), null, false,
                "Temporarily unavailable", "\u063a\u064a\u0631 \u0645\u062a\u0627\u062d \u0645\u0624\u0642\u062a\u0627"), user);

        verify(auditService).recordMenuAvailabilityChanged(
                companyId, brandId, user.userId(), existing.getId(),
                item.getId(), outlet.getId(), false, false, true);
    }

    @Test
    void marksExistingOverrideAvailableAndClearsReasons() throws Exception {
        BranchAvailability existing = availability(false);
        stubOwnership();
        when(kitchenRepository.findAccessibleById(kitchen.getId()))
                .thenReturn(Optional.of(kitchen));
        when(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(
                item.getId(), outlet.getId())).thenReturn(Optional.of(existing));
        when(availabilityRepository.save(existing)).thenReturn(existing);

        service.setAvailability(new SetBranchAvailabilityCommand(
                item.getId(), outlet.getId(), kitchen.getId(), true, null, null), user);

        assertThat(existing.isAvailable()).isTrue();
        assertThat(existing.getUnavailableReasonEn()).isNull();
        assertThat(existing.getUnavailableReasonAr()).isNull();
        verify(availabilityRepository).save(existing);
        verify(auditService).recordMenuAvailabilityChanged(
                companyId, brandId, user.userId(), existing.getId(),
                item.getId(), outlet.getId(), false, true, true);
    }

    @Test
    void doesNotAuditAvailabilityChangeWhenPersistenceFails() throws Exception {
        BranchAvailability existing = availability(true);
        stubOwnership();
        when(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(
                item.getId(), outlet.getId())).thenReturn(Optional.of(existing));
        when(availabilityRepository.save(existing))
                .thenThrow(new IllegalStateException("database unavailable"));

        assertThatThrownBy(() -> service.setAvailability(
                        new SetBranchAvailabilityCommand(
                                item.getId(), outlet.getId(), null, false,
                                "Sold out", "\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646"),
                        user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("database unavailable");

        verify(auditService, never()).recordMenuAvailabilityChanged(
                any(), any(), any(), any(), any(), any(), any(), anyBoolean(), anyBoolean());
    }

    @Test
    void availabilityCheckFailsClosedWhenNoRecordExists() {
        stubOwnership();
        when(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(
                item.getId(), outlet.getId())).thenReturn(Optional.empty());

        assertThat(service.isAvailable(item.getId(), outlet.getId(), user)).isFalse();
        verify(permissionService).require(user, "menu.read", RequiredScope.brand(brandId));
    }

    @Test
    void listsOutletAvailabilityWithBrandReadScope() throws Exception {
        BranchAvailability unavailable = availability(false);
        BranchAvailabilityResponse response = new BranchAvailabilityResponse(
                unavailable.getId(), item.getId(), outlet.getId(), null, false,
                unavailable.getUnavailableReasonEn(), unavailable.getUnavailableReasonAr(), null);
        when(outletRepository.findAccessibleById(outlet.getId())).thenReturn(Optional.of(outlet));
        when(availabilityRepository.findAccessibleByOutletId(outlet.getId(), false))
                .thenReturn(List.of(unavailable));
        when(mapper.toResponses(List.of(unavailable))).thenReturn(List.of(response));

        assertThat(service.listOutletAvailability(outlet.getId(), false, user))
                .containsExactly(response);
        verify(permissionService).require(user, "menu.read", RequiredScope.brand(brandId));
    }

    @Test
    void rejectsCrossBrandOutletBeforeMutation() throws Exception {
        Outlet otherOutlet = new Outlet(
                companyId, UUID.randomUUID(), "Other", "\u0622\u062e\u0631", OutletType.PHYSICAL_BRANCH);
        setId(otherOutlet, UUID.randomUUID());
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(outletRepository.findAccessibleById(otherOutlet.getId()))
                .thenReturn(Optional.of(otherOutlet));

        assertThatThrownBy(() -> service.setAvailability(new SetBranchAvailabilityCommand(
                        item.getId(), otherOutlet.getId(), kitchen.getId(), true, null, null), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Branch availability target not found");

        verify(permissionService, never()).require(any(), any(), any());
        verify(availabilityRepository, never()).save(any());
    }

    private void stubOwnership() {
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(outletRepository.findAccessibleById(outlet.getId())).thenReturn(Optional.of(outlet));
    }

    private BranchAvailability availability(boolean available) throws Exception {
        BranchAvailability availability = new BranchAvailability(
                item.getId(), outlet.getId(), available ? kitchen.getId() : null, available,
                available ? null : "Sold out",
                available ? null : "\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646");
        setId(availability, UUID.randomUUID());
        return availability;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
