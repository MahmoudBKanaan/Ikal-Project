package com.ikal.ops.menu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemPrice;
import com.ikal.ops.menu.dto.CreateMenuItemPriceCommand;
import com.ikal.ops.menu.dto.MenuItemPriceResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemPriceCommand;
import com.ikal.ops.menu.mapper.MenuItemPriceMapper;
import com.ikal.ops.menu.repository.MenuItemPriceRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.repository.IkalCompanyRepository;
import com.ikal.ops.platformorder.domain.SalesChannel;
import com.ikal.ops.platformorder.domain.SalesChannelStatus;
import com.ikal.ops.platformorder.domain.SalesChannelType;
import com.ikal.ops.platformorder.repository.SalesChannelRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultMenuItemPricingServiceTest {
    @Mock private MenuItemPriceRepository priceRepository;
    @Mock private MenuItemRepository itemRepository;
    @Mock private OutletRepository outletRepository;
    @Mock private SalesChannelRepository salesChannelRepository;
    @Mock private IkalCompanyRepository companyRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private MenuItemPriceMapper mapper;

    private DefaultMenuItemPricingService service;
    private UUID companyId;
    private UUID brandId;
    private MenuItem item;
    private CurrentUser user;

    @BeforeEach
    void setUp() throws Exception {
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        item = new MenuItem(
                companyId, brandId, UUID.randomUUID(), UUID.randomUUID(), null,
                "Premium Burger", "\u0628\u0631\u063a\u0631 \u0641\u0627\u062e\u0631",
                "Premium presentation", "\u062a\u0642\u062f\u064a\u0645 \u0641\u0627\u062e\u0631",
                null, 12, null);
        setId(item, UUID.randomUUID());
        user = new CurrentUser(
                UUID.randomUUID(), companyId, "pricing-manager",
                Set.of("menu.read", "menu.price.manage"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        service = new DefaultMenuItemPricingService(
                priceRepository, itemRepository, outletRepository,
                salesChannelRepository, companyRepository,
                permissionService, auditService, mapper);
    }

    @Test
    void createsGlobalPriceWithBrandPermissionAndAudit() {
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(priceRepository.findAccessibleByMenuItemId(item.getId())).thenReturn(List.of());
        when(priceRepository.save(any(MenuItemPrice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.createPrice(new CreateMenuItemPriceCommand(
                item.getId(), null, null, new BigDecimal("39.0000"), "SAR", true,
                LocalDate.of(2026, 7, 13), null), user);

        ArgumentCaptor<MenuItemPrice> captor = ArgumentCaptor.forClass(MenuItemPrice.class);
        verify(priceRepository).save(captor.capture());
        assertThat(captor.getValue().getMenuItemId()).isEqualTo(item.getId());
        assertThat(captor.getValue().getPrice()).isEqualByComparingTo("39.0000");
        verify(permissionService).require(user, "menu.price.manage", RequiredScope.brand(brandId));
        ArgumentCaptor<AuditCommand> auditCaptor = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(auditCaptor.capture());
        AuditCommand audit = auditCaptor.getValue();
        assertThat(audit.ikalCompanyId()).isEqualTo(companyId);
        assertThat(audit.brandId()).isEqualTo(brandId);
        assertThat(audit.actorUserId()).isEqualTo(user.userId());
        assertThat(audit.action()).isEqualTo("menu.price.created");
        assertThat(audit.resourceType()).isEqualTo("MENU_ITEM_PRICE");
        assertThat(audit.resourceId()).isEqualTo(captor.getValue().getId());
        assertThat(audit.detailsJson()).isNull();

        InOrder persistenceThenAudit = inOrder(priceRepository, auditService);
        persistenceThenAudit.verify(priceRepository).save(any(MenuItemPrice.class));
        persistenceThenAudit.verify(auditService).record(any(AuditCommand.class));
    }

    @Test
    void rejectsOverlappingActivePriceForSameScope() throws Exception {
        MenuItemPrice existing = price("30.0000", LocalDate.of(2026, 7, 1), null);
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(priceRepository.findAccessibleByMenuItemId(item.getId()))
                .thenReturn(List.of(existing));

        assertThatThrownBy(() -> service.createPrice(new CreateMenuItemPriceCommand(
                        item.getId(), null, null, new BigDecimal("35.0000"), "SAR", true,
                        LocalDate.of(2026, 7, 13), null), user))
                .isInstanceOf(jakarta.persistence.OptimisticLockException.class)
                .hasMessage("Active menu item price date range overlaps");

        verify(priceRepository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    @Test
    void updatesAmountThroughDedicatedPriceChangeAudit() throws Exception {
        MenuItemPrice price = price("30.0000", LocalDate.of(2026, 7, 1), null);
        when(priceRepository.findAccessibleById(price.getId())).thenReturn(Optional.of(price));
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(priceRepository.findAccessibleByMenuItemId(item.getId()))
                .thenReturn(List.of(price));
        when(priceRepository.save(price)).thenReturn(price);

        service.updatePrice(price.getId(), new UpdateMenuItemPriceCommand(
                new BigDecimal("39.0000"), "SAR", true,
                LocalDate.of(2026, 7, 1), null, 0L), user);

        assertThat(price.getPrice()).isEqualByComparingTo("39.0000");
        verify(auditService).recordMenuPriceChanged(
                companyId, brandId, user.userId(), price.getId(), item.getId(),
                new BigDecimal("30.0000"), new BigDecimal("39.0000"), "SAR");
        verify(auditService, never()).record(any());
    }

    @Test
    void doesNotAuditAmountChangeWhenPersistenceFails() throws Exception {
        MenuItemPrice price = price("30.0000", LocalDate.of(2026, 7, 1), null);
        when(priceRepository.findAccessibleById(price.getId())).thenReturn(Optional.of(price));
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(priceRepository.findAccessibleByMenuItemId(item.getId())).thenReturn(List.of(price));
        when(priceRepository.save(price)).thenThrow(new IllegalStateException("database unavailable"));

        assertThatThrownBy(() -> service.updatePrice(
                        price.getId(),
                        new UpdateMenuItemPriceCommand(
                                new BigDecimal("39.0000"), "SAR", true,
                                LocalDate.of(2026, 7, 1), null, 0L),
                        user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("database unavailable");

        verify(auditService, never()).recordMenuPriceChanged(
                any(), any(), any(), any(), any(), any(), any(), any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void auditsScheduleOnlyPriceChangeWithoutRecordingFinancialValues() throws Exception {
        MenuItemPrice price = price("30.0000", LocalDate.of(2026, 7, 1), null);
        when(priceRepository.findAccessibleById(price.getId())).thenReturn(Optional.of(price));
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(priceRepository.findAccessibleByMenuItemId(item.getId())).thenReturn(List.of(price));
        when(priceRepository.save(price)).thenReturn(price);

        service.updatePrice(
                price.getId(),
                new UpdateMenuItemPriceCommand(
                        new BigDecimal("30.0000"), "SAR", true,
                        LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), 0L),
                user);

        ArgumentCaptor<AuditCommand> captor = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(captor.capture());
        assertThat(captor.getValue().action()).isEqualTo("menu.price.schedule.updated");
        assertThat(captor.getValue().resourceType()).isEqualTo("MENU_ITEM_PRICE");
        assertThat(captor.getValue().resourceId()).isEqualTo(price.getId());
        assertThat(captor.getValue().detailsJson()).isNull();
        verify(auditService, never()).recordMenuPriceChanged(
                any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void auditsCurrencyOnlyChangeWithExactScopeAndWithoutAmountAudit() throws Exception {
        MenuItemPrice price = price("30.0000", LocalDate.of(2026, 7, 1), null);
        when(priceRepository.findAccessibleById(price.getId())).thenReturn(Optional.of(price));
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(priceRepository.findAccessibleByMenuItemId(item.getId())).thenReturn(List.of(price));
        when(priceRepository.save(price)).thenReturn(price);

        service.updatePrice(
                price.getId(),
                new UpdateMenuItemPriceCommand(
                        new BigDecimal("30.0000"), "AED", true,
                        LocalDate.of(2026, 7, 1), null, 0L),
                user);

        ArgumentCaptor<AuditCommand> captor = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(captor.capture());
        AuditCommand audit = captor.getValue();
        assertThat(audit.ikalCompanyId()).isEqualTo(companyId);
        assertThat(audit.brandId()).isEqualTo(brandId);
        assertThat(audit.actorUserId()).isEqualTo(user.userId());
        assertThat(audit.action()).isEqualTo("menu.price.currency.updated");
        assertThat(audit.resourceType()).isEqualTo("MENU_ITEM_PRICE");
        assertThat(audit.resourceId()).isEqualTo(price.getId());
        assertThat(audit.detailsJson()).isNull();
        verify(auditService, never()).recordMenuPriceChanged(
                any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void auditsPriceDeactivationWithExactScopeAndResource() throws Exception {
        MenuItemPrice price = price("30.0000", LocalDate.of(2026, 7, 1), null);
        when(priceRepository.findAccessibleById(price.getId())).thenReturn(Optional.of(price));
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(priceRepository.save(price)).thenReturn(price);

        service.deactivatePrice(price.getId(), "Seasonal price ended", 0L, user);

        ArgumentCaptor<AuditCommand> captor = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(captor.capture());
        AuditCommand audit = captor.getValue();
        assertThat(audit.ikalCompanyId()).isEqualTo(companyId);
        assertThat(audit.brandId()).isEqualTo(brandId);
        assertThat(audit.actorUserId()).isEqualTo(user.userId());
        assertThat(audit.action()).isEqualTo("menu.price.deactivated");
        assertThat(audit.resourceType()).isEqualTo("MENU_ITEM_PRICE");
        assertThat(audit.resourceId()).isEqualTo(price.getId());
        assertThat(audit.detailsJson()).isNull();
    }

    @Test
    void resolvesFirstEffectiveCandidateServerSide() throws Exception {
        MenuItemPrice outletSpecific = price("37.0000", LocalDate.of(2026, 7, 1), null);
        MenuItemPrice global = price("39.0000", LocalDate.of(2026, 7, 1), null);
        UUID outletId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 7, 13);
        MenuItemPriceResponse response = new MenuItemPriceResponse(
                outletSpecific.getId(), item.getId(), outletId, channelId,
                outletSpecific.getPrice(), "SAR", true,
                outletSpecific.getValidFrom(), null, outletSpecific.getStatus());
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(priceRepository.findEffectiveCandidates(item.getId(), outletId, channelId, date))
                .thenReturn(List.of(outletSpecific, global));
        when(mapper.toResponse(outletSpecific)).thenReturn(response);
        CurrentUser customerPricingUser = new CurrentUser(
                UUID.randomUUID(), companyId, "customer-pricing-context",
                Set.of("menu.read"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));

        assertThat(service.resolveEffectivePrice(
                        item.getId(), outletId, channelId, date, customerPricingUser))
                .isEqualTo(response);
        verify(permissionService).require(
                customerPricingUser, "menu.read", RequiredScope.brand(brandId));
    }

    @Test
    void rejectsCrossCompanyItemBeforeRepositoryMutation() throws Exception {
        MenuItem otherItem = new MenuItem(
                UUID.randomUUID(), brandId, UUID.randomUUID(), UUID.randomUUID(), null,
                "Other", "\u0622\u062e\u0631", "Other", "\u0622\u062e\u0631", null, 1, null);
        setId(otherItem, UUID.randomUUID());
        when(itemRepository.findAccessibleById(otherItem.getId())).thenReturn(Optional.of(otherItem));

        assertThatThrownBy(() -> service.createPrice(new CreateMenuItemPriceCommand(
                        otherItem.getId(), null, null, BigDecimal.ONE, "SAR", true,
                        LocalDate.of(2026, 7, 13), null), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Menu item not found");

        verify(permissionService, never()).require(any(), any(), any());
        verify(priceRepository, never()).save(any());
    }

    @Test
    void returnsAuthoritativeActivePriceContextAndCompanyCurrency() throws Exception {
        IkalCompany company = new IkalCompany("Ikal", "إكال", "IKAL");
        setId(company, companyId);
        Outlet outlet = new Outlet(
                companyId, brandId, "Riyadh", "الرياض", OutletType.PHYSICAL_BRANCH);
        setId(outlet, UUID.randomUUID());
        SalesChannel channel = new SalesChannel(
                "IKAL_APP", "Ikal app", "تطبيق إكال", SalesChannelType.PUBLIC);
        setId(channel, UUID.randomUUID());
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(companyRepository.findAccessibleById(companyId)).thenReturn(Optional.of(company));
        when(outletRepository.findAllByBrandIdAndStatusAndDeletedAtIsNullOrderByNameEnAsc(
                brandId, OutletStatus.ACTIVE)).thenReturn(List.of(outlet));
        when(salesChannelRepository.findAllByStatusAndDeletedAtIsNullOrderByCodeAsc(
                SalesChannelStatus.ACTIVE)).thenReturn(List.of(channel));

        var context = service.getPriceContext(item.getId(), user);

        assertThat(context.currency()).isEqualTo("SAR");
        assertThat(context.businessDate()).isNotNull();
        assertThat(context.outlets()).singleElement().satisfies(option -> {
            assertThat(option.id()).isEqualTo(outlet.getId());
            assertThat(option.nameAr()).isEqualTo("الرياض");
        });
        assertThat(context.salesChannels()).singleElement().satisfies(option -> {
            assertThat(option.id()).isEqualTo(channel.getId());
            assertThat(option.code()).isEqualTo("IKAL_APP");
        });
        verify(permissionService).require(
                user, "menu.price.manage", RequiredScope.brand(brandId));
    }

    @Test
    void rejectsStaleUpdateAndDeactivationBeforePersistence() throws Exception {
        MenuItemPrice price = price("30.0000", LocalDate.of(2026, 7, 1), null);
        when(priceRepository.findAccessibleById(price.getId())).thenReturn(Optional.of(price));

        assertThatThrownBy(() -> service.updatePrice(
                        price.getId(), new UpdateMenuItemPriceCommand(
                                new BigDecimal("31.0000"), "SAR", true,
                                LocalDate.of(2026, 7, 1), null, 9L), user))
                .isInstanceOf(jakarta.persistence.OptimisticLockException.class);
        assertThatThrownBy(() -> service.deactivatePrice(
                        price.getId(), "Expired", 9L, user))
                .isInstanceOf(jakarta.persistence.OptimisticLockException.class);

        verify(priceRepository, never()).save(any());
        verify(itemRepository, never()).findAccessibleById(any());
    }

    private MenuItemPrice price(String amount, LocalDate validFrom, LocalDate validTo)
            throws Exception {
        MenuItemPrice price = new MenuItemPrice(
                item.getId(), null, null, new BigDecimal(amount), "SAR", true,
                validFrom, validTo);
        setId(price, UUID.randomUUID());
        setVersion(price, 0L);
        return price;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }

    private static void setVersion(BaseEntity entity, Long version) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("version");
        field.setAccessible(true);
        field.set(entity, version);
    }
}
