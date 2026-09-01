package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.menu.dto.PublicMenuCatalogResponse;
import com.ikal.ops.menu.service.MenuItemPricingService;
import com.ikal.ops.menu.service.MenuPublicQueryService;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.platformorder.domain.SalesChannel;
import com.ikal.ops.platformorder.domain.SalesChannelStatus;
import com.ikal.ops.platformorder.repository.SalesChannelRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultCashierMenuServiceTest {
    @Mock private BrandRepository brands;
    @Mock private OutletRepository outlets;
    @Mock private SalesChannelRepository salesChannels;
    @Mock private MenuPublicQueryService publicMenus;
    @Mock private MenuItemPricingService pricing;
    @Mock private PermissionService permissions;
    @Mock private Outlet outlet;
    @Mock private Brand brand;
    @Mock private SalesChannel salesChannel;

    @Test
    void derivesTheBrandFromAnAuthorizedExactOutletScope() {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), companyId, "cashier",
                Set.of("orders.order.manage"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, outletId)));
        when(outlets.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));
        when(outlet.belongsToIkalCompany(companyId)).thenReturn(true);
        when(outlet.getStatus()).thenReturn(OutletStatus.ACTIVE);
        when(outlet.getBrandId()).thenReturn(brandId);
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(companyId)).thenReturn(true);
        when(brand.getStatus()).thenReturn(BrandStatus.ACTIVE);
        when(brand.getBrandCode()).thenReturn("LOKMA");
        when(salesChannels.findByCodeAndDeletedAtIsNull("IN_BRANCH"))
                .thenReturn(Optional.of(salesChannel));
        when(salesChannel.getStatus()).thenReturn(SalesChannelStatus.ACTIVE);
        when(salesChannel.getId()).thenReturn(channelId);
        when(publicMenus.getBrandMenu("LOKMA", "en"))
                .thenReturn(new PublicMenuCatalogResponse(
                        null, List.of(), List.of(), List.of(), List.of()));

        var result = service().getMenu(outletId, "en", user);

        assertThat(result.brandId()).isEqualTo(brandId);
        assertThat(result.outletId()).isEqualTo(outletId);
        assertThat(result.salesChannelId()).isEqualTo(channelId);
        verify(permissions).require(
                user, "orders.order.manage", RequiredScope.outlet(outletId));
        verify(brands).findAccessibleById(brandId);
    }

    private DefaultCashierMenuService service() {
        return new DefaultCashierMenuService(
                brands, outlets, salesChannels, publicMenus, pricing, permissions);
    }
}
