package com.ikal.ops.menu.service;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.brand.repository.BrandContactProfileRepository;
import com.ikal.ops.brand.domain.BrandContactProfile;
import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemPrice;
import com.ikal.ops.menu.domain.MenuItemModifierGroup;
import com.ikal.ops.menu.domain.MenuItemSpecificationGroup;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.domain.ModifierGroupStatus;
import com.ikal.ops.menu.domain.PriceStatus;
import com.ikal.ops.menu.domain.BranchAvailability;
import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.ItemSpecificationOption;
import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.domain.ModifierGroup;
import com.ikal.ops.menu.domain.SpecificationGroup;
import com.ikal.ops.menu.domain.SpecificationGroupOption;
import com.ikal.ops.menu.domain.SpecificationGroupStatus;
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
import com.ikal.ops.menu.repository.MenuItemSpecificationGroupRepository;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.menu.repository.ModifierGroupRepository;
import com.ikal.ops.menu.repository.ModifierRepository;
import com.ikal.ops.menu.repository.SpecificationGroupOptionRepository;
import com.ikal.ops.menu.repository.SpecificationGroupRepository;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.platformorder.repository.SalesChannelRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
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
public class DefaultMenuPublicQueryService implements MenuPublicQueryService {
    private static final String CATALOG_IMAGE_PREFIX = "/catalog/";
    private static final String VERSIONED_CATALOG_IMAGE_PREFIX = "/catalog/v1/";
    private final BrandRepository brands;
    private final BrandContactProfileRepository brandContacts;
    private final MenuRepository menus;
    private final MenuCategoryRepository categories;
    private final MenuItemRepository items;
    private final MenuItemPriceRepository prices;
    private final MenuItemModifierGroupRepository itemGroups;
    private final ModifierGroupRepository groups;
    private final ModifierRepository modifiers;
    private final ItemSpecificationRepository specifications;
    private final ItemSpecificationOptionRepository options;
    private final MenuItemSpecificationGroupRepository specificationGroupAssignments;
    private final SpecificationGroupRepository specificationGroups;
    private final SpecificationGroupOptionRepository specificationGroupOptions;
    private final BranchAvailabilityRepository availability;
    private final OutletRepository outlets;
    private final FileAssetRepository fileAssets;
    private final SalesChannelRepository salesChannels;
    private final MenuMapper menuMapper;
    private final MenuCategoryMapper categoryMapper;
    private final MenuItemPriceMapper priceMapper;
    private final ModifierGroupMapper groupMapper;
    private final ModifierMapper modifierMapper;
    private final ItemSpecificationMapper specificationMapper;
    private final ItemSpecificationOptionMapper optionMapper;
    private final BranchAvailabilityMapper availabilityMapper;

    public DefaultMenuPublicQueryService(
            BrandRepository brands, BrandContactProfileRepository brandContacts,
            MenuRepository menus, MenuCategoryRepository categories,
            MenuItemRepository items, MenuItemPriceRepository prices,
            MenuItemModifierGroupRepository itemGroups, ModifierGroupRepository groups,
            ModifierRepository modifiers, ItemSpecificationRepository specifications,
            ItemSpecificationOptionRepository options,
            MenuItemSpecificationGroupRepository specificationGroupAssignments,
            SpecificationGroupRepository specificationGroups,
            SpecificationGroupOptionRepository specificationGroupOptions,
            BranchAvailabilityRepository availability,
            OutletRepository outlets, FileAssetRepository fileAssets,
            SalesChannelRepository salesChannels,
            MenuMapper menuMapper, MenuCategoryMapper categoryMapper,
            MenuItemPriceMapper priceMapper, ModifierGroupMapper groupMapper,
            ModifierMapper modifierMapper, ItemSpecificationMapper specificationMapper,
            ItemSpecificationOptionMapper optionMapper,
            BranchAvailabilityMapper availabilityMapper) {
        this.brands = Objects.requireNonNull(brands);
        this.brandContacts = Objects.requireNonNull(brandContacts);
        this.menus = Objects.requireNonNull(menus);
        this.categories = Objects.requireNonNull(categories);
        this.items = Objects.requireNonNull(items);
        this.prices = Objects.requireNonNull(prices);
        this.itemGroups = Objects.requireNonNull(itemGroups);
        this.groups = Objects.requireNonNull(groups);
        this.modifiers = Objects.requireNonNull(modifiers);
        this.specifications = Objects.requireNonNull(specifications);
        this.options = Objects.requireNonNull(options);
        this.specificationGroupAssignments = Objects.requireNonNull(specificationGroupAssignments);
        this.specificationGroups = Objects.requireNonNull(specificationGroups);
        this.specificationGroupOptions = Objects.requireNonNull(specificationGroupOptions);
        this.availability = Objects.requireNonNull(availability);
        this.outlets = Objects.requireNonNull(outlets);
        this.fileAssets = Objects.requireNonNull(fileAssets);
        this.salesChannels = Objects.requireNonNull(salesChannels);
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
        return getBrandMenu(brandCode, null, locale);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicMenuCatalogResponse getBrandMenu(
            String brandCode, String salesChannelCode, String locale) {
        Brand brand = loadBrand(brandCode);
        UUID salesChannelId = resolveSalesChannelId(salesChannelCode);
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
        CatalogRelations relations = loadCatalogRelations(activeItems, brand);
        return new PublicMenuCatalogResponse(
                publicBrand(brand, locale),
                activeMenus.stream().map(menu -> publicMenu(menu, locale)).toList(),
                activeCategories.stream().map(category -> publicCategory(category, locale)).toList(),
                activeItems.stream().map(item -> publicItem(item, locale)).toList(),
                activeItems.stream()
                        .map(item -> publicItemDetail(item, locale, relations, salesChannelId))
                        .toList(),
                salesChannelId);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicMenuItemDetailResponse getMenuItem(UUID menuItemId, String locale) {
        return getMenuItem(menuItemId, null, locale);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicMenuItemDetailResponse getMenuItem(
            UUID menuItemId, String salesChannelCode, String locale) {
        Objects.requireNonNull(menuItemId, "menuItemId is required");
        UUID salesChannelId = resolveSalesChannelId(salesChannelCode);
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
        return publicItemDetail(
                item, locale, loadCatalogRelations(List.of(item), brand), salesChannelId);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicMenuItemDetailResponse previewMenuItem(UUID menuItemId, String locale) {
        Objects.requireNonNull(menuItemId, "menuItemId is required");
        MenuItem item = items.findAccessibleById(menuItemId)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
        Brand brand = brands.findAccessibleById(item.getBrandId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(item.getIkalCompanyId()))
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
        menus.findAccessibleById(item.getMenuId())
                .filter(menu -> menu.getBrandId().equals(brand.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
        categories.findAccessibleById(item.getMenuCategoryId())
                .filter(category -> category.getMenuId().equals(item.getMenuId()))
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
        return publicItemDetail(item, locale, loadCatalogRelations(List.of(item), brand), null);
    }

    private PublicMenuItemDetailResponse publicItemDetail(
            MenuItem item, String locale, CatalogRelations relations, UUID salesChannelId) {
        List<MenuItemPrice> activePrices = relations.pricesByItem().getOrDefault(item.getId(), List.of());
        if (salesChannelId != null) {
            activePrices = activePrices.stream()
                    .filter(price -> price.getSalesChannelId() == null
                            || salesChannelId.equals(price.getSalesChannelId()))
                    .toList();
        }
        List<ModifierGroup> activeGroups = relations.groupsByItem().getOrDefault(item.getId(), List.of());
        List<Modifier> activeModifiers = relations.modifiersByItem().getOrDefault(item.getId(), List.of());
        List<ItemSpecification> itemSpecifications =
                relations.specificationsByItem().getOrDefault(item.getId(), List.of());
        List<ItemSpecificationOption> itemOptions =
                relations.optionsByItem().getOrDefault(item.getId(), List.of());
        List<SpecificationGroup> reusableGroups =
                relations.reusableGroupsByItem().getOrDefault(item.getId(), List.of());
        List<SpecificationGroupOption> reusableOptions =
                relations.reusableOptionsByItem().getOrDefault(item.getId(), List.of());
        List<PublicItemSpecificationResponse> publicSpecifications = new ArrayList<>();
        publicSpecifications.addAll(itemSpecifications.stream().map(specification ->
                new PublicItemSpecificationResponse(
                        specification.getId(), specification.getMenuItemId(), specification.getNameEn(),
                        specification.getNameAr(), display(specification.getNameAr(), specification.getNameEn(), locale),
                        specification.getType(), specification.isRequired(),
                        specification.isRequired() ? 1 : 0, 1)).toList());
        publicSpecifications.addAll(reusableGroups.stream().map(group ->
                new PublicItemSpecificationResponse(
                        group.getId(), item.getId(), group.getNameEn(), group.getNameAr(),
                        display(group.getNameAr(), group.getNameEn(), locale), null, group.isRequired(),
                        group.getMinSelections(), group.getMaxSelections())).toList());
        List<PublicItemSpecificationOptionResponse> publicOptions = new ArrayList<>();
        publicOptions.addAll(itemOptions.stream().map(option -> new PublicItemSpecificationOptionResponse(
                option.getId(), option.getSpecificationId(), option.getNameEn(), option.getNameAr(),
                display(option.getNameAr(), option.getNameEn(), locale), option.getPriceDelta(),
                option.getSortOrder(), option.isDefaultOption())).toList());
        publicOptions.addAll(reusableOptions.stream().map(option -> new PublicItemSpecificationOptionResponse(
                option.getId(), option.getSpecificationGroupId(), option.getNameEn(), option.getNameAr(),
                display(option.getNameAr(), option.getNameEn(), locale), option.getPriceDelta(),
                option.getSortOrder(), option.isDefaultOption())).toList());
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
                publicSpecifications,
                publicOptions,
                availabilityMapper.toResponses(
                        relations.availabilityByItem().getOrDefault(item.getId(), List.of())));
    }

    private CatalogRelations loadCatalogRelations(List<MenuItem> menuItems, Brand brand) {
        List<UUID> itemIds = menuItems.stream().map(MenuItem::getId).distinct().toList();
        if (itemIds.isEmpty()) {
            return CatalogRelations.empty();
        }

        Map<UUID, List<MenuItemPrice>> pricesByItem = prices.findAccessibleByMenuItemIds(itemIds).stream()
                .filter(price -> price.getStatus() == PriceStatus.ACTIVE)
                .collect(Collectors.groupingBy(
                        MenuItemPrice::getMenuItemId, LinkedHashMap::new, Collectors.toList()));

        List<MenuItemModifierGroup> links = itemGroups.findAccessibleByMenuItemIds(itemIds);
        Set<UUID> groupIds = links.stream()
                .map(MenuItemModifierGroup::getModifierGroupId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<UUID, ModifierGroup> activeGroupById = groupIds.isEmpty()
                ? Map.of()
                : groups.findAccessibleByIds(groupIds).stream()
                        .filter(group -> group.getBrandId().equals(brand.getId()))
                        .filter(group -> group.getStatus() == ModifierGroupStatus.ACTIVE)
                        .collect(Collectors.toMap(ModifierGroup::getId, Function.identity()));
        Map<UUID, List<ModifierGroup>> groupsByItem = new LinkedHashMap<>();
        for (MenuItemModifierGroup link : links) {
            ModifierGroup group = activeGroupById.get(link.getModifierGroupId());
            if (group != null) {
                groupsByItem.computeIfAbsent(link.getMenuItemId(), ignored -> new ArrayList<>()).add(group);
            }
        }

        Map<UUID, List<Modifier>> modifiersByGroup = activeGroupById.isEmpty()
                ? Map.of()
                : modifiers.findActiveAccessibleByModifierGroupIds(activeGroupById.keySet()).stream()
                        .collect(Collectors.groupingBy(
                                Modifier::getModifierGroupId, LinkedHashMap::new, Collectors.toList()));
        Map<UUID, List<Modifier>> modifiersByItem = new LinkedHashMap<>();
        groupsByItem.forEach((itemId, itemModifierGroups) -> itemModifierGroups.forEach(group ->
                modifiersByItem.computeIfAbsent(itemId, ignored -> new ArrayList<>())
                        .addAll(modifiersByGroup.getOrDefault(group.getId(), List.of()))));

        List<ItemSpecification> allSpecifications = specifications.findAccessibleByMenuItemIds(itemIds);
        Map<UUID, List<ItemSpecification>> specificationsByItem =
                allSpecifications.stream().collect(Collectors.groupingBy(
                        ItemSpecification::getMenuItemId, LinkedHashMap::new, Collectors.toList()));
        List<UUID> specificationIds = allSpecifications.stream()
                .map(ItemSpecification::getId)
                .toList();
        Map<UUID, List<ItemSpecificationOption>> optionsBySpecification = specificationIds.isEmpty()
                ? Map.of()
                : options.findAccessibleBySpecificationIds(specificationIds).stream()
                        .collect(Collectors.groupingBy(
                                ItemSpecificationOption::getSpecificationId,
                                LinkedHashMap::new, Collectors.toList()));
        Map<UUID, List<ItemSpecificationOption>> optionsByItem = new LinkedHashMap<>();
        specificationsByItem.forEach((itemId, itemSpecifications) -> itemSpecifications.forEach(specification ->
                optionsByItem.computeIfAbsent(itemId, ignored -> new ArrayList<>())
                        .addAll(optionsBySpecification.getOrDefault(specification.getId(), List.of()))));

        List<MenuItemSpecificationGroup> reusableLinks =
                specificationGroupAssignments.findAccessibleByMenuItemIds(itemIds);
        Set<UUID> reusableGroupIds = reusableLinks.stream()
                .map(MenuItemSpecificationGroup::getSpecificationGroupId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<UUID, SpecificationGroup> activeReusableGroupById = reusableGroupIds.isEmpty()
                ? Map.of()
                : specificationGroups.findAccessibleByIds(reusableGroupIds).stream()
                        .filter(group -> group.getBrandId().equals(brand.getId()))
                        .filter(group -> group.getStatus() == SpecificationGroupStatus.ACTIVE)
                        .collect(Collectors.toMap(SpecificationGroup::getId, Function.identity()));
        Map<UUID, List<SpecificationGroup>> reusableGroupsByItem = new LinkedHashMap<>();
        for (MenuItemSpecificationGroup link : reusableLinks) {
            SpecificationGroup group = activeReusableGroupById.get(link.getSpecificationGroupId());
            if (group != null) {
                reusableGroupsByItem.computeIfAbsent(link.getMenuItemId(), ignored -> new ArrayList<>()).add(group);
            }
        }
        Map<UUID, List<SpecificationGroupOption>> reusableOptionsByGroup = activeReusableGroupById.isEmpty()
                ? Map.of()
                : specificationGroupOptions.findAccessibleByGroupIds(activeReusableGroupById.keySet()).stream()
                        .filter(option -> option.getStatus() == SpecificationGroupStatus.ACTIVE)
                        .collect(Collectors.groupingBy(
                                SpecificationGroupOption::getSpecificationGroupId,
                                LinkedHashMap::new, Collectors.toList()));
        Map<UUID, List<SpecificationGroupOption>> reusableOptionsByItem = new LinkedHashMap<>();
        reusableGroupsByItem.forEach((itemId, itemSpecificationGroups) ->
                itemSpecificationGroups.forEach(group ->
                        reusableOptionsByItem.computeIfAbsent(itemId, ignored -> new ArrayList<>())
                                .addAll(reusableOptionsByGroup.getOrDefault(group.getId(), List.of()))));

        Map<UUID, List<BranchAvailability>> availabilityByItem = availability
                .findAccessibleByMenuItemIds(itemIds).stream()
                .collect(Collectors.groupingBy(
                        BranchAvailability::getMenuItemId, LinkedHashMap::new, Collectors.toList()));
        return new CatalogRelations(
                pricesByItem, groupsByItem, modifiersByItem, specificationsByItem,
                optionsByItem, reusableGroupsByItem, reusableOptionsByItem, availabilityByItem);
    }

    private record CatalogRelations(
            Map<UUID, List<MenuItemPrice>> pricesByItem,
            Map<UUID, List<ModifierGroup>> groupsByItem,
            Map<UUID, List<Modifier>> modifiersByItem,
            Map<UUID, List<ItemSpecification>> specificationsByItem,
            Map<UUID, List<ItemSpecificationOption>> optionsByItem,
            Map<UUID, List<SpecificationGroup>> reusableGroupsByItem,
            Map<UUID, List<SpecificationGroupOption>> reusableOptionsByItem,
            Map<UUID, List<BranchAvailability>> availabilityByItem) {
        private static CatalogRelations empty() {
            return new CatalogRelations(
                    Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
        }
    }

    private Brand loadBrand(String brandCode) {
        if (brandCode == null || brandCode.isBlank()) {
            throw new IllegalArgumentException("Brand not found");
        }
        return brands.findPublicActiveByBrandCode(brandCode.trim())
                .filter(this::isPublicBrand)
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
    }

    private UUID resolveSalesChannelId(String salesChannelCode) {
        if (salesChannelCode == null || salesChannelCode.isBlank()) {
            return null;
        }
        return salesChannels.findByCodeAndDeletedAtIsNull(
                        salesChannelCode.trim().toUpperCase(java.util.Locale.ROOT))
                .filter(channel -> channel.isActive())
                .map(com.ikal.ops.platformorder.domain.SalesChannel::getId)
                .orElseThrow(() -> new IllegalArgumentException("Sales channel not found"));
    }

    private boolean isPublicBrand(Brand brand) {
        return brand != null && brand.getStatus() == BrandStatus.ACTIVE && !brand.isDeleted();
    }

    private PublicBrandResponse publicBrand(Brand brand, String locale) {
        BrandContactProfile contact = brandContacts.findActiveByBrandId(brand.getId()).orElse(null);
        return new PublicBrandResponse(
                brand.getBrandCode(), brand.getNameEn(), brand.getNameAr(),
                display(brand.getNameAr(), brand.getNameEn(), locale),
                brand.getBrandType(), brand.getPositioning(),
                brand.getDescriptionEn(), brand.getDescriptionAr(),
                display(brand.getDescriptionAr(), brand.getDescriptionEn(), locale),
                contact == null ? null : contact.getImageUrl(),
                contact == null ? null : contact.getPhone(),
                contact == null ? null : contact.getEmail(),
                contact == null ? null : contact.getGoogleMapsUrl(),
                contact == null ? null : contact.getInstagramUrl(),
                contact == null ? null : contact.getTiktokUrl(),
                contact == null ? null : contact.getSnapchatUrl(),
                contact == null ? null : contact.getWhatsappUrl());
    }

    private PublicMenuItemResponse publicItem(MenuItem item, String locale) {
        String imageFileId = publicImageFileId(item);
        return new PublicMenuItemResponse(
                item.getId(), item.getBrandId(), item.getMenuId(), item.getMenuCategoryId(),
                item.getDisplayNameEn(), item.getDisplayNameAr(),
                display(item.getDisplayNameAr(), item.getDisplayNameEn(), locale),
                item.getDescriptionEn(), item.getDescriptionAr(),
                display(item.getDescriptionAr(), item.getDescriptionEn(), locale),
                imageFileId,
                item.getCaloriesKcal(),
                item.getEstimatedPrepMinutes(), item.getPreparationStation(),
                publicImageUrl(item, imageFileId));
    }

    private static String publicImageUrl(MenuItem item, String publicImageFileId) {
        if (publicImageFileId == null || publicImageFileId.startsWith("/")) {
            return publicImageFileId;
        }
        return "/api/v1/public/menu-items/" + item.getId()
                + "/image?v=" + publicImageFileId;
    }

    private PublicMenuResponse publicMenu(Menu menu, String locale) {
        return new PublicMenuResponse(menu.getId(), menu.getBrandId(), menu.getNameEn(),
                menu.getNameAr(), display(menu.getNameAr(), menu.getNameEn(), locale));
    }

    private PublicMenuCategoryResponse publicCategory(MenuCategory category, String locale) {
        return new PublicMenuCategoryResponse(category.getId(), category.getMenuId(),
                category.getParentCategoryId(), category.getNameEn(), category.getNameAr(),
                display(category.getNameAr(), category.getNameEn(), locale), categoryIconUrl(category),
                category.getSortOrder());
    }

    private static String categoryIconUrl(MenuCategory category) {
        if (!org.springframework.util.StringUtils.hasText(category.getIconFileId())) return null;
        return "/api/v1/public/menu-categories/" + category.getId()
                + "/icon?v=" + category.getIconFileId();
    }

    private static String display(String valueAr, String valueEn, String locale) {
        return LocalizedDisplayFieldResolver.resolve(valueAr, valueEn, locale);
    }

    private static String versionedCatalogImagePath(String imageFileId) {
        if (imageFileId == null || !imageFileId.startsWith(CATALOG_IMAGE_PREFIX)
                || imageFileId.startsWith(VERSIONED_CATALOG_IMAGE_PREFIX)) {
            return imageFileId;
        }
        return VERSIONED_CATALOG_IMAGE_PREFIX + imageFileId.substring(CATALOG_IMAGE_PREFIX.length());
    }

    private String publicImageFileId(MenuItem item) {
        String imageFileId = item.getImageFileId();
        if (imageFileId == null) {
            return null;
        }
        if (imageFileId.startsWith(CATALOG_IMAGE_PREFIX)) {
            return versionedCatalogImagePath(imageFileId);
        }
        final UUID assetId;
        try {
            assetId = UUID.fromString(imageFileId);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
        return fileAssets.findAccessibleByIdAndIkalCompanyId(assetId, item.getIkalCompanyId())
                .filter(asset -> asset.getPurpose() == FilePurpose.MENU_IMAGE)
                .filter(asset -> asset.getBrandId() == null
                        || item.getBrandId().equals(asset.getBrandId()))
                .filter(asset -> asset.hasPassedVirusScan())
                .map(asset -> assetId.toString())
                .orElse(null);
    }
}
