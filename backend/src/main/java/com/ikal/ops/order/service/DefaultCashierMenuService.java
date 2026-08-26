package com.ikal.ops.order.service;

import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.PublicModifierGroupResponse;
import com.ikal.ops.menu.dto.PublicModifierResponse;
import com.ikal.ops.menu.service.MenuItemPricingService;
import com.ikal.ops.menu.service.MenuPublicQueryService;
import com.ikal.ops.order.dto.CashierMenuResponse;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.platformorder.domain.SalesChannelStatus;
import com.ikal.ops.platformorder.repository.SalesChannelRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCashierMenuService implements CashierMenuService {
    private static final String MANAGE = "orders.order.manage";
    private static final String IN_BRANCH = "IN_BRANCH";
    private static final ZoneId RIYADH = ZoneId.of("Asia/Riyadh");

    private final BrandRepository brands;
    private final OutletRepository outlets;
    private final SalesChannelRepository salesChannels;
    private final MenuPublicQueryService publicMenus;
    private final MenuItemPricingService pricing;
    private final PermissionService permissions;

    public DefaultCashierMenuService(
            BrandRepository brands,
            OutletRepository outlets,
            SalesChannelRepository salesChannels,
            MenuPublicQueryService publicMenus,
            MenuItemPricingService pricing,
            PermissionService permissions) {
        this.brands = Objects.requireNonNull(brands);
        this.outlets = Objects.requireNonNull(outlets);
        this.salesChannels = Objects.requireNonNull(salesChannels);
        this.publicMenus = Objects.requireNonNull(publicMenus);
        this.pricing = Objects.requireNonNull(pricing);
        this.permissions = Objects.requireNonNull(permissions);
    }

    @Override
    @Transactional(readOnly = true)
    public CashierMenuResponse getMenu(
            UUID brandId, UUID outletId, String locale, CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        permissions.require(user, MANAGE, RequiredScope.outlet(outletId));
        var brand = brands.findAccessibleById(brandId)
                .filter(value -> value.belongsToIkalCompany(user.ikalCompanyId()))
                .filter(value -> value.getStatus() == BrandStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
        outlets.findAccessibleById(outletId)
                .filter(value -> value.belongsToIkalCompany(user.ikalCompanyId()))
                .filter(value -> value.belongsToBrand(brandId))
                .filter(value -> value.getStatus() == OutletStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("Outlet not found"));
        var channel = salesChannels.findByCodeAndDeletedAtIsNull(IN_BRANCH)
                .filter(value -> value.getStatus() == SalesChannelStatus.ACTIVE)
                .orElseThrow(() -> new IllegalStateException("In-branch sales channel is unavailable"));
        var catalog = publicMenus.getBrandMenu(brand.getBrandCode(), normalizedLocale(locale));
        CurrentUser pricingUser = pricingUser(user, brandId, outletId);
        List<CashierMenuResponse.Item> menuItems = new ArrayList<>();
        for (PublicMenuItemDetailResponse detail : catalog.itemDetails()) {
            boolean available = detail.availability().stream()
                    .anyMatch(value -> outletId.equals(value.outletId()) && value.available());
            if (!available) continue;
            try {
                var price = pricing.resolveEffectivePrice(
                        detail.item().id(), outletId, channel.getId(),
                        LocalDate.now(RIYADH), pricingUser);
                menuItems.add(toItem(detail, price.price(), price.currency()));
            } catch (IllegalArgumentException ignored) {
                // An item without a current in-branch price is deliberately not sellable.
            }
        }
        Set<UUID> categoryIds = menuItems.stream()
                .map(CashierMenuResponse.Item::categoryId)
                .collect(Collectors.toSet());
        var categories = catalog.categories().stream()
                .filter(value -> categoryIds.contains(value.id()))
                .map(value -> new CashierMenuResponse.Category(
                        value.id(), value.displayName(), value.iconUrl(), value.sortOrder()))
                .toList();
        return new CashierMenuResponse(
                brandId, outletId, channel.getId(), categories, List.copyOf(menuItems));
    }

    private static CashierMenuResponse.Item toItem(
            PublicMenuItemDetailResponse detail, String price, String currency) {
        Map<UUID, PublicModifierResponse> modifiers = detail.modifiers().stream()
                .collect(Collectors.toMap(PublicModifierResponse::id, Function.identity()));
        List<CashierMenuResponse.ModifierGroup> groups = detail.modifierGroups().stream()
                .map(group -> toModifierGroup(group, modifiers))
                .toList();
        var specifications = detail.specifications().stream()
                .map(specification -> new CashierMenuResponse.Specification(
                        specification.id(), specification.displayName(), specification.type(),
                        specification.required(), specification.minSelections(),
                        specification.maxSelections(), detail.specificationOptions().stream()
                                .filter(option -> specification.id().equals(option.specificationId()))
                                .map(option -> new CashierMenuResponse.SpecificationOption(
                                        option.id(), option.displayName(),
                                        option.priceDelta().toPlainString(), option.defaultOption()))
                                .toList()))
                .toList();
        return new CashierMenuResponse.Item(
                detail.item().id(), detail.item().menuCategoryId(), detail.item().displayName(),
                detail.item().displayDescription(), detail.item().imageUrl(), price, currency,
                groups, specifications);
    }

    private static CashierMenuResponse.ModifierGroup toModifierGroup(
            PublicModifierGroupResponse group, Map<UUID, PublicModifierResponse> modifiers) {
        List<CashierMenuResponse.Modifier> values = modifiers.values().stream()
                .filter(modifier -> group.id().equals(modifier.modifierGroupId()))
                .map(modifier -> new CashierMenuResponse.Modifier(
                        modifier.id(), modifier.displayName(), modifier.priceDelta().toPlainString()))
                .toList();
        return new CashierMenuResponse.ModifierGroup(
                group.id(), group.displayName(), group.required(),
                group.minSelections() == null ? 0 : group.minSelections(),
                group.maxSelections() == null ? values.size() : group.maxSelections(), values);
    }

    private static CurrentUser pricingUser(CurrentUser user, UUID brandId, UUID outletId) {
        Set<String> permissions = new HashSet<>(user.permissions());
        permissions.add("menu.read");
        Set<ResolvedScope> scopes = new HashSet<>(user.scopes());
        scopes.add(ResolvedScope.of(ScopeType.BRAND, brandId));
        scopes.add(ResolvedScope.of(ScopeType.OUTLET, outletId));
        return new CurrentUser(
                user.userId(), user.ikalCompanyId(), user.subject(), permissions, scopes);
    }

    private static String normalizedLocale(String locale) {
        return "ar".equalsIgnoreCase(locale) ? "ar" : "en";
    }
}
