package com.ikal.ops.menu.service;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemModifierGroup;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.domain.ModifierGroupStatus;
import com.ikal.ops.menu.domain.ModifierStatus;
import com.ikal.ops.menu.domain.PriceStatus;
import com.ikal.ops.menu.dto.PublicBrandResponse;
import com.ikal.ops.menu.dto.PublicMenuCatalogResponse;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.PublicMenuItemResponse;
import com.ikal.ops.menu.dto.PublicItemSpecificationOptionResponse;
import com.ikal.ops.menu.dto.PublicItemSpecificationResponse;
import com.ikal.ops.menu.dto.PublicMenuCategoryResponse;
import com.ikal.ops.menu.dto.PublicMenuResponse;
import com.ikal.ops.menu.dto.PublicModifierGroupResponse;
import com.ikal.ops.menu.dto.PublicModifierResponse;
import com.ikal.ops.menu.dto.PublicOutletResponse;
import com.ikal.ops.menu.mapper.BranchAvailabilityMapper;
import com.ikal.ops.menu.mapper.ItemSpecificationMapper;
import com.ikal.ops.menu.mapper.ItemSpecificationOptionMapper;
import com.ikal.ops.menu.mapper.MenuCategoryMapper;
import com.ikal.ops.menu.mapper.MenuItemPriceMapper;
import com.ikal.ops.menu.mapper.MenuMapper;
import com.ikal.ops.menu.mapper.ModifierGroupMapper;
import com.ikal.ops.menu.mapper.ModifierMapper;
import com.ikal.ops.menu.repository.BranchAvailabilityRepository;
import com.ikal.ops.menu.repository.ItemSpecificationOptionRepository;
import com.ikal.ops.menu.repository.ItemSpecificationRepository;
import com.ikal.ops.menu.repository.MenuCategoryRepository;
import com.ikal.ops.menu.repository.MenuItemModifierGroupRepository;
import com.ikal.ops.menu.repository.MenuItemPriceRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.menu.repository.ModifierGroupRepository;
import com.ikal.ops.menu.repository.ModifierRepository;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.outlet.domain.OutletStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultMenuPublicQueryService implements MenuPublicQueryService {
    private final BrandRepository brands;
    private final MenuRepository menus;
    private final MenuCategoryRepository categories;
    private final MenuItemRepository items;
    private final MenuItemPriceRepository prices;
    private final MenuItemModifierGroupRepository itemGroups;
    private final ModifierGroupRepository groups;
    private final ModifierRepository modifiers;
    private final ItemSpecificationRepository specifications;
    private final ItemSpecificationOptionRepository options;
    private final BranchAvailabilityRepository availability;
    private final OutletRepository outlets;
    private final MenuMapper menuMapper;
    private final MenuCategoryMapper categoryMapper;
    private final MenuItemPriceMapper priceMapper;
    private final ModifierGroupMapper groupMapper;
    private final ModifierMapper modifierMapper;
    private final ItemSpecificationMapper specificationMapper;
    private final ItemSpecificationOptionMapper optionMapper;
    private final BranchAvailabilityMapper availabilityMapper;

    public DefaultMenuPublicQueryService(
            BrandRepository brands, MenuRepository menus, MenuCategoryRepository categories,
            MenuItemRepository items, MenuItemPriceRepository prices,
            MenuItemModifierGroupRepository itemGroups, ModifierGroupRepository groups,
            ModifierRepository modifiers, ItemSpecificationRepository specifications,
            ItemSpecificationOptionRepository options, BranchAvailabilityRepository availability,
            OutletRepository outlets,
            MenuMapper menuMapper, MenuCategoryMapper categoryMapper,
            MenuItemPriceMapper priceMapper, ModifierGroupMapper groupMapper,
            ModifierMapper modifierMapper, ItemSpecificationMapper specificationMapper,
            ItemSpecificationOptionMapper optionMapper,
            BranchAvailabilityMapper availabilityMapper) {
        this.brands = Objects.requireNonNull(brands);
        this.menus = Objects.requireNonNull(menus);
        this.categories = Objects.requireNonNull(categories);
        this.items = Objects.requireNonNull(items);
        this.prices = Objects.requireNonNull(prices);
        this.itemGroups = Objects.requireNonNull(itemGroups);
        this.groups = Objects.requireNonNull(groups);
        this.modifiers = Objects.requireNonNull(modifiers);
        this.specifications = Objects.requireNonNull(specifications);
        this.options = Objects.requireNonNull(options);
        this.availability = Objects.requireNonNull(availability);
        this.outlets = Objects.requireNonNull(outlets);
        this.menuMapper = Objects.requireNonNull(menuMapper);
        this.categoryMapper = Objects.requireNonNull(categoryMapper);
        this.priceMapper = Objects.requireNonNull(priceMapper);
        this.groupMapper = Objects.requireNonNull(groupMapper);
        this.modifierMapper = Objects.requireNonNull(modifierMapper);
        this.specificationMapper = Objects.requireNonNull(specificationMapper);
        this.optionMapper = Objects.requireNonNull(optionMapper);
        this.availabilityMapper = Objects.requireNonNull(availabilityMapper);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicBrandResponse> listBrands(String locale) {
        return brands.findPublicActiveBrands().stream()
                .filter(this::isPublicBrand)
                .map(brand -> publicBrand(brand, locale))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PublicBrandResponse getBrand(String brandCode, String locale) {
        return publicBrand(loadBrand(brandCode), locale);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicOutletResponse> getBrandOutlets(String brandCode, String locale) {
        Brand brand = loadBrand(brandCode);
        List<com.ikal.ops.outlet.domain.Outlet> activeOutlets = outlets
                .findAllByBrandIdAndStatusAndDeletedAtIsNullOrderByNameEnAsc(
                        brand.getId(), OutletStatus.ACTIVE).stream()
                .filter(outlet -> outlet.getIkalCompanyId().equals(brand.getIkalCompanyId()))
                .toList();
        if (activeOutlets.isEmpty()) {
            return List.of();
        }
        UUID defaultOutletId = activeOutlets.stream()
                .filter(com.ikal.ops.outlet.domain.Outlet::isDefaultOutlet)
                .map(com.ikal.ops.outlet.domain.Outlet::getId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Active brand outlets must include a backend-designated default outlet"));
        return activeOutlets.stream()
                .sorted(java.util.Comparator
                        .comparing((com.ikal.ops.outlet.domain.Outlet outlet) ->
                                outlet.getId().equals(defaultOutletId)).reversed()
                        .thenComparing(com.ikal.ops.outlet.domain.Outlet::getNameEn))
                .map(outlet -> new PublicOutletResponse(
                        outlet.getId(), outlet.getNameEn(), outlet.getNameAr(),
                        display(outlet.getNameAr(), outlet.getNameEn(), locale),
                        outlet.getOutletType(), outlet.getCity(), outlet.getAddressEn(),
                        outlet.getAddressAr(), outlet.getLatitude(), outlet.getLongitude(),
                        outlet.getId().equals(defaultOutletId)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PublicMenuCatalogResponse getBrandMenu(String brandCode, String locale) {
        Brand brand = loadBrand(brandCode);
        List<Menu> activeMenus = menus.searchAccessible(brand.getId(), MenuStatus.ACTIVE, null);
        List<MenuCategory> activeCategories = new ArrayList<>();
        List<MenuItem> activeItems = new ArrayList<>();
        for (Menu menu : activeMenus) {
            activeCategories.addAll(categories.searchAccessible(
                    menu.getId(), null, MenuCategoryStatus.ACTIVE, null));
            activeItems.addAll(items.searchAccessible(
                            brand.getIkalCompanyId(), brand.getId(), menu.getId(), null,
                            MenuItemStatus.ACTIVE, null).stream()
                    .filter(item -> item.getStatus() == MenuItemStatus.ACTIVE)
                    .toList());
        }
        return new PublicMenuCatalogResponse(
                publicBrand(brand, locale),
                activeMenus.stream().map(menu -> publicMenu(menu, locale)).toList(),
                activeCategories.stream().map(category -> publicCategory(category, locale)).toList(),
                activeItems.stream().map(item -> publicItem(item, locale)).toList(),
                activeItems.stream().map(item -> publicItemDetail(item, brand, locale)).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public PublicMenuItemDetailResponse getMenuItem(UUID menuItemId, String locale) {
        Objects.requireNonNull(menuItemId, "menuItemId is required");
        MenuItem item = items.findAccessibleById(menuItemId)
                .filter(candidate -> candidate.getStatus() == MenuItemStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
        Brand brand = brands.findAccessibleById(item.getBrandId())
                .filter(this::isPublicBrand)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
        if (!brand.getIkalCompanyId().equals(item.getIkalCompanyId())) {
            throw new IllegalArgumentException("Menu item not found");
        }
        menus.findAccessibleById(item.getMenuId())
                .filter(menu -> menu.getBrandId().equals(brand.getId()))
                .filter(menu -> menu.getStatus() == MenuStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
        categories.findAccessibleById(item.getMenuCategoryId())
                .filter(category -> category.getMenuId().equals(item.getMenuId()))
                .filter(category -> category.getStatus() == MenuCategoryStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
        return publicItemDetail(item, brand, locale);
    }

    private PublicMenuItemDetailResponse publicItemDetail(MenuItem item, Brand brand, String locale) {
        List<com.ikal.ops.menu.domain.MenuItemPrice> activePrices = prices
                .findAccessibleByMenuItemId(item.getId()).stream()
                .filter(price -> price.getStatus() == PriceStatus.ACTIVE)
                .toList();
        List<com.ikal.ops.menu.domain.ModifierGroup> activeGroups = itemGroups
                .findAccessibleByMenuItemId(item.getId()).stream()
                .map(MenuItemModifierGroup::getModifierGroupId)
                .map(groups::findAccessibleById)
                .flatMap(java.util.Optional::stream)
                .filter(group -> group.getBrandId().equals(brand.getId()))
                .filter(group -> group.getStatus() == ModifierGroupStatus.ACTIVE)
                .toList();
        List<com.ikal.ops.menu.domain.Modifier> activeModifiers = activeGroups.stream()
                .flatMap(group -> modifiers.searchAccessible(
                        group.getId(), ModifierStatus.ACTIVE, null).stream())
                .toList();
        List<com.ikal.ops.menu.domain.ItemSpecification> itemSpecifications =
                specifications.searchAccessible(item.getId(), null, null);
        List<com.ikal.ops.menu.domain.ItemSpecificationOption> itemOptions = itemSpecifications.stream()
                .flatMap(specification -> options.searchAccessible(
                        specification.getId(), null).stream())
                .toList();
        return new PublicMenuItemDetailResponse(
                publicItem(item, locale), priceMapper.toResponses(activePrices),
                activeGroups.stream().map(group -> new PublicModifierGroupResponse(
                        group.getId(), group.getBrandId(), group.getNameEn(), group.getNameAr(),
                        display(group.getNameAr(), group.getNameEn(), locale), group.isRequired(),
                        group.getMinSelections(), group.getMaxSelections())).toList(),
                activeModifiers.stream().map(modifier -> new PublicModifierResponse(
                        modifier.getId(), modifier.getModifierGroupId(), modifier.getNameEn(),
                        modifier.getNameAr(), display(modifier.getNameAr(), modifier.getNameEn(), locale),
                        modifier.getPriceDelta())).toList(),
                itemSpecifications.stream().map(specification -> new PublicItemSpecificationResponse(
                        specification.getId(), specification.getMenuItemId(), specification.getNameEn(),
                        specification.getNameAr(), display(specification.getNameAr(), specification.getNameEn(), locale),
                        specification.getType(), specification.isRequired())).toList(),
                itemOptions.stream().map(option -> new PublicItemSpecificationOptionResponse(
                        option.getId(), option.getSpecificationId(), option.getNameEn(), option.getNameAr(),
                        display(option.getNameAr(), option.getNameEn(), locale), option.getPriceDelta(),
                        option.getSortOrder(), option.isDefaultOption())).toList(),
                availabilityMapper.toResponses(availability.findAccessibleByMenuItemId(item.getId())));
    }

    private Brand loadBrand(String brandCode) {
        if (brandCode == null || brandCode.isBlank()) {
            throw new IllegalArgumentException("Brand not found");
        }
        return brands.findPublicActiveByBrandCode(brandCode.trim())
                .filter(this::isPublicBrand)
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
    }

    private boolean isPublicBrand(Brand brand) {
        return brand != null && brand.getStatus() == BrandStatus.ACTIVE && !brand.isDeleted();
    }

    private PublicBrandResponse publicBrand(Brand brand, String locale) {
        return new PublicBrandResponse(
                brand.getBrandCode(), brand.getNameEn(), brand.getNameAr(),
                display(brand.getNameAr(), brand.getNameEn(), locale),
                brand.getBrandType(), brand.getPositioning(),
                brand.getDescriptionEn(), brand.getDescriptionAr(),
                display(brand.getDescriptionAr(), brand.getDescriptionEn(), locale));
    }

    private PublicMenuItemResponse publicItem(MenuItem item, String locale) {
        return new PublicMenuItemResponse(
                item.getId(), item.getBrandId(), item.getMenuId(), item.getMenuCategoryId(),
                item.getDisplayNameEn(), item.getDisplayNameAr(),
                display(item.getDisplayNameAr(), item.getDisplayNameEn(), locale),
                item.getDescriptionEn(), item.getDescriptionAr(),
                display(item.getDescriptionAr(), item.getDescriptionEn(), locale), item.getImageFileId(),
                item.getCaloriesKcal(),
                item.getEstimatedPrepMinutes(), item.getPreparationStation());
    }

    private PublicMenuResponse publicMenu(Menu menu, String locale) {
        return new PublicMenuResponse(menu.getId(), menu.getBrandId(), menu.getNameEn(),
                menu.getNameAr(), display(menu.getNameAr(), menu.getNameEn(), locale));
    }

    private PublicMenuCategoryResponse publicCategory(MenuCategory category, String locale) {
        return new PublicMenuCategoryResponse(category.getId(), category.getMenuId(),
                category.getParentCategoryId(), category.getNameEn(), category.getNameAr(),
                display(category.getNameAr(), category.getNameEn(), locale), category.getSortOrder());
    }

    private static String display(String valueAr, String valueEn, String locale) {
        return LocalizedDisplayFieldResolver.resolve(valueAr, valueEn, locale);
    }
}
