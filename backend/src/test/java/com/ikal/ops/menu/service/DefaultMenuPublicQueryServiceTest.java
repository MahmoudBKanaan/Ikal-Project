package com.ikal.ops.menu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandContactProfile;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.repository.BrandContactProfileRepository;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemPrice;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.domain.MenuItemSpecificationGroup;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.domain.SpecificationGroup;
import com.ikal.ops.menu.domain.SpecificationGroupOption;
import com.ikal.ops.menu.dto.PublicBrandResponse;
import com.ikal.ops.menu.dto.PublicMenuCatalogResponse;
import com.ikal.ops.menu.dto.PublicMenuItemResponse;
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
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.platformorder.repository.SalesChannelRepository;
import com.ikal.ops.platformorder.domain.SalesChannel;
import com.ikal.ops.platformorder.domain.SalesChannelType;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultMenuPublicQueryServiceTest {
    @Mock private BrandRepository brands;
    @Mock private BrandContactProfileRepository brandContacts;
    @Mock private MenuRepository menus;
    @Mock private MenuCategoryRepository categories;
    @Mock private MenuItemRepository items;
    @Mock private MenuItemPriceRepository prices;
    @Mock private MenuItemModifierGroupRepository itemGroups;
    @Mock private ModifierGroupRepository groups;
    @Mock private ModifierRepository modifiers;
    @Mock private ItemSpecificationRepository specifications;
    @Mock private ItemSpecificationOptionRepository options;
    @Mock private MenuItemSpecificationGroupRepository specificationGroupAssignments;
    @Mock private SpecificationGroupRepository specificationGroups;
    @Mock private SpecificationGroupOptionRepository specificationGroupOptions;
    @Mock private BranchAvailabilityRepository availability;
    @Mock private OutletRepository outlets;
    @Mock private FileAssetRepository fileAssets;
    @Mock private SalesChannelRepository salesChannels;
    @Mock private MenuMapper menuMapper;
    @Mock private MenuCategoryMapper categoryMapper;
    @Mock private MenuItemPriceMapper priceMapper;
    @Mock private ModifierGroupMapper groupMapper;
    @Mock private ModifierMapper modifierMapper;
    @Mock private ItemSpecificationMapper specificationMapper;
    @Mock private ItemSpecificationOptionMapper optionMapper;
    @Mock private BranchAvailabilityMapper availabilityMapper;

    private DefaultMenuPublicQueryService service;

    @BeforeEach
    void setUp() {
        service = new DefaultMenuPublicQueryService(
                brands, brandContacts, menus, categories, items, prices, itemGroups, groups, modifiers,
                specifications, options, specificationGroupAssignments, specificationGroups,
                specificationGroupOptions, availability, outlets, fileAssets, salesChannels,
                menuMapper, categoryMapper,
                priceMapper, groupMapper, modifierMapper, specificationMapper,
                optionMapper, availabilityMapper);
        org.mockito.Mockito.lenient()
                .when(specificationGroupAssignments.findAccessibleByMenuItemIds(any()))
                .thenReturn(List.of());
    }

    @Test
    void listsOnlyActivePublicOutletsForResolvedBrandWithLocalizedName() throws Exception {
        Brand luqma = brand("LUQMA", "Luqma", "لقمة");
        Outlet outlet = new Outlet(
                luqma.getIkalCompanyId(), luqma.getId(), "Abha Branch", "فرع أبها",
                OutletType.PHYSICAL_BRANCH);
        setId(outlet, UUID.randomUUID());
        outlet.makeDefault();
        outlet.updateLocation("Abha", "King Fahd Road", "طريق الملك فهد", null, null);
        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(luqma));
        when(outlets.findAllByBrandIdAndStatusAndDeletedAtIsNullOrderByNameEnAsc(
                luqma.getId(), OutletStatus.ACTIVE)).thenReturn(List.of(outlet));

        assertThat(service.getBrandOutlets("LUQMA", "ar"))
                .singleElement()
                .satisfies(response -> {
                    assertThat(response.displayName()).isEqualTo("فرع أبها");
                    assertThat(response.city()).isEqualTo("Abha");
                    assertThat(response.addressAr()).isEqualTo("طريق الملك فهد");
                    assertThat(response.isDefault()).isTrue();
                });
    }

    @Test
    void rejectsActiveOutletDataWithoutBackendDesignatedDefault() throws Exception {
        Brand luqma = brand("LUQMA", "Luqma", "لقمة");
        Outlet outlet = new Outlet(
                luqma.getIkalCompanyId(), luqma.getId(), "Abha Branch", "فرع أبها",
                OutletType.PHYSICAL_BRANCH);
        setId(outlet, UUID.randomUUID());
        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(luqma));
        when(outlets.findAllByBrandIdAndStatusAndDeletedAtIsNullOrderByNameEnAsc(
                luqma.getId(), OutletStatus.ACTIVE)).thenReturn(List.of(outlet));

        assertThatThrownBy(() -> service.getBrandOutlets("LUQMA", "ar"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Active brand outlets must include a backend-designated default outlet");
    }

    @Test
    void listsOnlyRepositoryApprovedPublicBrandsUsingSafeDto() throws Exception {
        Brand luqma = brand("LUQMA", "Luqma", "\u0644\u0642\u0645\u0629");
        BrandContactProfile contact = new BrandContactProfile(
                luqma.getIkalCompanyId(), luqma.getId(), null, null, null,
                "https://www.instagram.com/luqma.test", null, null,
                "/catalog/v1/brands/luqma.webp", "https://wa.me/966500000000", UUID.randomUUID());
        when(brands.findPublicActiveBrands()).thenReturn(List.of(luqma));
        when(brandContacts.findActiveByBrandId(luqma.getId())).thenReturn(Optional.of(contact));

        assertThat(service.listBrands("ar-SA"))
                .singleElement()
                .satisfies(response -> {
                    assertThat(response.brandCode()).isEqualTo("LUQMA");
                    assertThat(response.nameAr()).isEqualTo("\u0644\u0642\u0645\u0629");
                    assertThat(response.displayName()).isEqualTo("\u0644\u0642\u0645\u0629");
                    assertThat(response.imageUrl()).isEqualTo("/catalog/v1/brands/luqma.webp");
                    assertThat(response.instagramUrl())
                            .isEqualTo("https://www.instagram.com/luqma.test");
                    assertThat(response.whatsappUrl()).isEqualTo("https://wa.me/966500000000");
                });
        assertThat(PublicBrandResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("ikalCompanyId", "legalEntityId");
        assertThat(PublicMenuItemResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("ikalCompanyId", "productId");
        verify(brands).findPublicActiveBrands();
    }

    @Test
    void defenseInDepthFiltersInactiveBrandEvenIfRepositoryReturnsIt() throws Exception {
        Brand active = brand("LUQMA", "Luqma", "لقمة");
        Brand inactive = brand("HIDDEN", "Hidden", "مخفي");
        inactive.deactivate("not public");
        when(brands.findPublicActiveBrands()).thenReturn(List.of(inactive, active));

        assertThat(service.listBrands("en"))
                .extracting(PublicBrandResponse::brandCode)
                .containsExactly("LUQMA");
    }

    @Test
    void inactiveBrandCannotBeResolvedByPublicDetailsOrMenuEvenIfRepositoryReturnsIt()
            throws Exception {
        Brand inactive = brand("HIDDEN", "Hidden", "مخفي");
        inactive.deactivate("not public");
        when(brands.findPublicActiveByBrandCode("HIDDEN")).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> service.getBrand("HIDDEN", "en"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Brand not found");
        assertThatThrownBy(() -> service.getBrandMenu("HIDDEN", "en"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Brand not found");
        verify(menus, never()).searchAccessible(any(), any(), any());
    }

    @Test
    void repositoryPublicQueriesExplicitlyRequireActiveAndNotDeletedBrands() throws Exception {
        String repository = java.nio.file.Files.readString(java.nio.file.Path.of("src", "main",
                "java", "com", "ikal", "ops", "brand", "repository", "BrandRepository.java"));
        assertThat(repository)
                .contains("brand.status = com.ikal.ops.brand.domain.BrandStatus.ACTIVE")
                .contains("brand.deletedAt is null")
                .contains("lower(brand.brandCode) = lower(:brandCode)");
    }

    @Test
    void resolvesPublicBrandCodeCaseInsensitivelyThroughRepository() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "\u0644\u0642\u0645\u0629");
        when(brands.findPublicActiveByBrandCode("luqma")).thenReturn(Optional.of(brand));

        assertThat(service.getBrand("  luqma  ", "en").brandCode()).isEqualTo("LUQMA");
        verify(brands).findPublicActiveByBrandCode("luqma");
    }

    @Test
    void rejectsInactiveMenuItemFromPublicDetail() throws Exception {
        MenuItem item = new MenuItem(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null,
                "Hidden", "\u0645\u062e\u0641\u064a", "Hidden", "\u0645\u062e\u0641\u064a", null, 1, null);
        setId(item, UUID.randomUUID());
        item.deactivate("Not public");
        when(items.findAccessibleById(item.getId())).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> service.getMenuItem(item.getId(), "en"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Menu item not found");
    }

    @Test
    void previewsInactiveItemThroughThePublicProjectionWithoutPublishingIt() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "لقمة");
        Menu menu = new Menu(brand.getId(), "Draft menu", "قائمة مسودة");
        setId(menu, UUID.randomUUID());
        menu.deactivate("Draft");
        MenuCategory category = new MenuCategory(
                menu.getId(), null, "Draft category", "فئة مسودة", 1);
        setId(category, UUID.randomUUID());
        category.deactivate("Draft");
        MenuItem item = new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), category.getId(), null,
                "Draft item", "عنصر مسودة", "Preview", "معاينة", null, 5, null);
        setId(item, UUID.randomUUID());
        item.deactivate("Draft");
        when(items.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(brands.findAccessibleById(brand.getId())).thenReturn(Optional.of(brand));
        when(menus.findAccessibleById(menu.getId())).thenReturn(Optional.of(menu));
        when(categories.findAccessibleById(category.getId())).thenReturn(Optional.of(category));
        when(prices.findAccessibleByMenuItemIds(List.of(item.getId()))).thenReturn(List.of());
        when(itemGroups.findAccessibleByMenuItemIds(List.of(item.getId()))).thenReturn(List.of());
        when(specifications.findAccessibleByMenuItemIds(List.of(item.getId()))).thenReturn(List.of());
        when(availability.findAccessibleByMenuItemIds(List.of(item.getId()))).thenReturn(List.of());
        when(priceMapper.toResponses(List.of())).thenReturn(List.of());
        when(availabilityMapper.toResponses(List.of())).thenReturn(List.of());

        assertThat(service.previewMenuItem(item.getId(), "ar").item())
                .satisfies(preview -> {
                    assertThat(preview.displayName()).isEqualTo("عنصر مسودة");
                    assertThat(preview.displayDescription()).isEqualTo("معاينة");
                });

        assertThatThrownBy(() -> service.getMenuItem(item.getId(), "ar"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Menu item not found");
    }

    @Test
    void previewExposesOnlyCleanBrandScopedMenuImageAssets() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "لقمة");
        Menu menu = new Menu(brand.getId(), "Draft menu", "قائمة مسودة");
        setId(menu, UUID.randomUUID());
        MenuCategory category = new MenuCategory(menu.getId(), null, "Draft", "مسودة", 1);
        setId(category, UUID.randomUUID());
        UUID imageId = UUID.randomUUID();
        MenuItem item = new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), category.getId(), null,
                "Draft item", "عنصر مسودة", "Preview", "معاينة", imageId.toString(), 5, null);
        setId(item, UUID.randomUUID());
        FileAsset asset = org.mockito.Mockito.mock(FileAsset.class);
        when(asset.getPurpose()).thenReturn(FilePurpose.MENU_IMAGE);
        when(asset.getBrandId()).thenReturn(brand.getId());
        when(asset.hasPassedVirusScan()).thenReturn(false, true);
        when(items.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(brands.findAccessibleById(brand.getId())).thenReturn(Optional.of(brand));
        when(menus.findAccessibleById(menu.getId())).thenReturn(Optional.of(menu));
        when(categories.findAccessibleById(category.getId())).thenReturn(Optional.of(category));
        when(prices.findAccessibleByMenuItemIds(List.of(item.getId()))).thenReturn(List.of());
        when(itemGroups.findAccessibleByMenuItemIds(List.of(item.getId()))).thenReturn(List.of());
        when(specifications.findAccessibleByMenuItemIds(List.of(item.getId()))).thenReturn(List.of());
        when(availability.findAccessibleByMenuItemIds(List.of(item.getId()))).thenReturn(List.of());
        when(priceMapper.toResponses(List.of())).thenReturn(List.of());
        when(availabilityMapper.toResponses(List.of())).thenReturn(List.of());
        when(fileAssets.findAccessibleByIdAndIkalCompanyId(imageId, brand.getIkalCompanyId()))
                .thenReturn(Optional.of(asset));

        assertThat(service.previewMenuItem(item.getId(), "en").item().imageFileId()).isNull();
        assertThat(service.previewMenuItem(item.getId(), "en").item().imageFileId())
                .isEqualTo(imageId.toString());
    }

    @Test
    void defenseInDepthFiltersInactiveMenuItemsFromPublicCatalog() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "\u0644\u0642\u0645\u0629");
        Menu menu = new Menu(brand.getId(), "Main menu", "\u0627\u0644\u0642\u0627\u0626\u0645\u0629");
        setId(menu, UUID.randomUUID());
        MenuItem active = new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), UUID.randomUUID(), null,
                "Visible", "\u0638\u0627\u0647\u0631", "Visible item", "\u0639\u0646\u0635\u0631 \u0638\u0627\u0647\u0631", null, 1, null);
        MenuItem inactive = new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), UUID.randomUUID(), null,
                "Hidden", "\u0645\u062e\u0641\u064a", "Hidden item", "\u0639\u0646\u0635\u0631 \u0645\u062e\u0641\u064a", null, 2, null);
        setId(active, UUID.randomUUID());
        setId(inactive, UUID.randomUUID());
        inactive.deactivate("Not public");
        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(brand));
        when(menus.searchAccessible(brand.getId(), MenuStatus.ACTIVE, null))
                .thenReturn(List.of(menu));
        when(categories.searchAccessible(menu.getId(), null, MenuCategoryStatus.ACTIVE, null))
                .thenReturn(List.of());
        when(items.searchAccessible(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), null,
                MenuItemStatus.ACTIVE, null))
                .thenReturn(List.of(inactive, active));

        assertThat(service.getBrandMenu("LUQMA", "en").items())
                .extracting(PublicMenuItemResponse::displayNameEn)
                .containsExactly("Visible");
    }

    @Test
    void filtersCatalogPricesByResolvedChannelInsteadOfRepositoryOrdering() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "لقمة");
        Menu menu = new Menu(brand.getId(), "Main menu", "القائمة");
        setId(menu, UUID.randomUUID());
        MenuItem item = new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), UUID.randomUUID(), null,
                "Meal", "وجبة", "Meal", "وجبة", null, 1, null);
        setId(item, UUID.randomUUID());
        UUID outletId = UUID.randomUUID();
        SalesChannel mobileChannel = new SalesChannel(
                "IKAL_APP", "Ikal App", "تطبيق إكال", SalesChannelType.PUBLIC);
        setId(mobileChannel, UUID.randomUUID());
        UUID otherChannelId = UUID.randomUUID();
        MenuItemPrice otherPrice = new MenuItemPrice(
                item.getId(), outletId, otherChannelId, new BigDecimal("18.0000"),
                "SAR", true, LocalDate.now(), null);
        MenuItemPrice mobilePrice = new MenuItemPrice(
                item.getId(), outletId, mobileChannel.getId(), new BigDecimal("20.0000"),
                "SAR", true, LocalDate.now(), null);
        MenuItemPrice globalPrice = new MenuItemPrice(
                item.getId(), outletId, null, new BigDecimal("22.0000"),
                "SAR", true, LocalDate.now(), null);

        when(salesChannels.findByCodeAndDeletedAtIsNull("IKAL_APP"))
                .thenReturn(Optional.of(mobileChannel));
        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(brand));
        when(menus.searchAccessible(brand.getId(), MenuStatus.ACTIVE, null)).thenReturn(List.of(menu));
        when(categories.searchAccessible(menu.getId(), null, MenuCategoryStatus.ACTIVE, null))
                .thenReturn(List.of());
        when(items.searchAccessible(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), null,
                MenuItemStatus.ACTIVE, null)).thenReturn(List.of(item));
        when(prices.findAccessibleByMenuItemIds(any()))
                .thenReturn(List.of(otherPrice, mobilePrice, globalPrice));
        when(itemGroups.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(specifications.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(availability.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(priceMapper.toResponses(any())).thenReturn(List.of());

        PublicMenuCatalogResponse response = service.getBrandMenu("LUQMA", "IKAL_APP", "en");

        assertThat(response.salesChannelId()).isEqualTo(mobileChannel.getId());
        ArgumentCaptor<List<MenuItemPrice>> capturedPrices = ArgumentCaptor.forClass(List.class);
        verify(priceMapper).toResponses(capturedPrices.capture());
        assertThat(capturedPrices.getValue()).containsExactly(mobilePrice, globalPrice);
    }

    @Test
    void publishesAssignedReusableSpecificationGroupsAndOnlyTheirActiveOptions() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "لقمة");
        Menu menu = new Menu(brand.getId(), "Main menu", "القائمة");
        setId(menu, UUID.randomUUID());
        MenuItem item = new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), UUID.randomUUID(), null,
                "Wrap", "راب", "Wrap", "راب", null, 1, null);
        setId(item, UUID.randomUUID());
        SpecificationGroup group = new SpecificationGroup(
                brand.getId(), "Sauces", "الصلصات", true, 1, 2);
        setId(group, UUID.randomUUID());
        SpecificationGroupOption active = new SpecificationGroupOption(
                group.getId(), "Garlic", "ثوم", new BigDecimal("2.0000"), 1, true);
        setId(active, UUID.randomUUID());
        SpecificationGroupOption inactive = new SpecificationGroupOption(
                group.getId(), "Hidden", "مخفي", BigDecimal.ZERO, 2, false);
        setId(inactive, UUID.randomUUID());
        inactive.deactivate();
        MenuItemSpecificationGroup assignment =
                new MenuItemSpecificationGroup(item.getId(), group.getId(), 3);
        setId(assignment, UUID.randomUUID());

        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(brand));
        when(menus.searchAccessible(brand.getId(), MenuStatus.ACTIVE, null)).thenReturn(List.of(menu));
        when(categories.searchAccessible(menu.getId(), null, MenuCategoryStatus.ACTIVE, null))
                .thenReturn(List.of());
        when(items.searchAccessible(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), null,
                MenuItemStatus.ACTIVE, null)).thenReturn(List.of(item));
        when(prices.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(itemGroups.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(specifications.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(specificationGroupAssignments.findAccessibleByMenuItemIds(any()))
                .thenReturn(List.of(assignment));
        when(specificationGroups.findAccessibleByIds(Set.of(group.getId())))
                .thenReturn(List.of(group));
        when(specificationGroupOptions.findAccessibleByGroupIds(Set.of(group.getId())))
                .thenReturn(List.of(active, inactive));
        when(availability.findAccessibleByMenuItemIds(any())).thenReturn(List.of());

        var detail = service.getBrandMenu("LUQMA", "en").itemDetails().getFirst();

        assertThat(detail.specifications()).singleElement().satisfies(specification -> {
            assertThat(specification.id()).isEqualTo(group.getId());
            assertThat(specification.displayName()).isEqualTo("Sauces");
            assertThat(specification.minSelections()).isEqualTo(1);
            assertThat(specification.maxSelections()).isEqualTo(2);
        });
        assertThat(detail.specificationOptions()).singleElement().satisfies(option -> {
            assertThat(option.id()).isEqualTo(active.getId());
            assertThat(option.specificationId()).isEqualTo(group.getId());
        });
    }

    @Test
    void bulkLoadsCatalogRelationsOnceForSeventyThreeItems() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "لقمة");
        Menu menu = new Menu(brand.getId(), "Main menu", "القائمة");
        setId(menu, UUID.randomUUID());
        UUID categoryId = UUID.randomUUID();
        List<MenuItem> menuItems = new ArrayList<>();
        for (int index = 0; index < 73; index++) {
            MenuItem item = new MenuItem(
                    brand.getIkalCompanyId(), brand.getId(), menu.getId(), categoryId, null,
                    "Item " + index, "عنصر " + index, "Description", "الوصف", null, index, null);
            setId(item, UUID.randomUUID());
            menuItems.add(item);
        }
        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(brand));
        when(menus.searchAccessible(brand.getId(), MenuStatus.ACTIVE, null)).thenReturn(List.of(menu));
        when(categories.searchAccessible(menu.getId(), null, MenuCategoryStatus.ACTIVE, null))
                .thenReturn(List.of());
        when(items.searchAccessible(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), null,
                MenuItemStatus.ACTIVE, null)).thenReturn(menuItems);
        when(prices.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(itemGroups.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(specifications.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(availability.findAccessibleByMenuItemIds(any())).thenReturn(List.of());

        PublicMenuCatalogResponse response = service.getBrandMenu("LUQMA", "ar");

        assertThat(response.itemDetails()).hasSize(73);
        verify(prices).findAccessibleByMenuItemIds(any());
        verify(itemGroups).findAccessibleByMenuItemIds(any());
        verify(specifications).findAccessibleByMenuItemIds(any());
        verify(availability).findAccessibleByMenuItemIds(any());
        verify(prices, never()).findAccessibleByMenuItemId(any());
        verify(itemGroups, never()).findAccessibleByMenuItemId(any());
        verify(groups, never()).findAccessibleById(any());
        verify(modifiers, never()).searchAccessible(any(), any(), any());
        verify(specifications, never()).searchAccessible(any(), any(), any());
        verify(options, never()).searchAccessible(any(), any());
        verify(availability, never()).findAccessibleByMenuItemId(any());
    }

    @Test
    void exposesBundledCatalogImagesThroughVersionedImmutableUrls() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "لقمة");
        Menu menu = new Menu(brand.getId(), "Main menu", "القائمة");
        setId(menu, UUID.randomUUID());
        MenuItem item = new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), UUID.randomUUID(), null,
                "Coffee", "قهوة", "Coffee", "قهوة", "/catalog/luqma/images/01.webp", 1, null);
        setId(item, UUID.randomUUID());
        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(brand));
        when(menus.searchAccessible(brand.getId(), MenuStatus.ACTIVE, null)).thenReturn(List.of(menu));
        when(categories.searchAccessible(menu.getId(), null, MenuCategoryStatus.ACTIVE, null))
                .thenReturn(List.of());
        when(items.searchAccessible(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), null,
                MenuItemStatus.ACTIVE, null)).thenReturn(List.of(item));
        when(prices.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(itemGroups.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(specifications.findAccessibleByMenuItemIds(any())).thenReturn(List.of());
        when(availability.findAccessibleByMenuItemIds(any())).thenReturn(List.of());

        assertThat(service.getBrandMenu("LUQMA", "ar").items())
                .singleElement()
                .extracting(PublicMenuItemResponse::imageFileId)
                .isEqualTo("/catalog/v1/luqma/images/01.webp");
    }

    @Test
    void rejectsPublicMenuItemWhenItsMenuBelongsToAnotherBrand() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "\u0644\u0642\u0645\u0629");
        MenuItem item = new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), UUID.randomUUID(), UUID.randomUUID(), null,
                "Pastry", "\u0645\u0639\u062c\u0646\u0627\u062a", "Premium", "\u0641\u0627\u062e\u0631", null, 5, null);
        setId(item, UUID.randomUUID());
        Menu foreignMenu = new Menu(
                UUID.randomUUID(), "Foreign", "\u0642\u0627\u0626\u0645\u0629 \u0623\u062e\u0631\u0649");
        setId(foreignMenu, item.getMenuId());
        when(items.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(brands.findAccessibleById(brand.getId())).thenReturn(Optional.of(brand));
        when(menus.findAccessibleById(item.getMenuId())).thenReturn(Optional.of(foreignMenu));

        assertThatThrownBy(() -> service.getMenuItem(item.getId(), "ar"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Menu item not found");

        verify(categories, never()).findAccessibleById(any());
    }

    @Test
    void fallsBackToEnglishDescriptionWhenArabicDescriptionIsMissing() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "\u0644\u0642\u0645\u0629");
        brand.updateDescription("Premium pastries", null);
        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(brand));

        PublicBrandResponse response = service.getBrand("LUQMA", "ar");

        assertThat(response.displayDescription()).isEqualTo("Premium pastries");
    }

    @Test
    void localizesEveryDisplayFieldInArabicPublicMenuCatalog() throws Exception {
        Brand brand = brand("LUQMA", "Luqma", "\u0644\u0642\u0645\u0629");
        brand.updateDescription("Premium pastries", "\u0645\u0639\u062c\u0646\u0627\u062a \u0641\u0627\u062e\u0631\u0629");
        Menu menu = new Menu(brand.getId(), "Main menu", "\u0627\u0644\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629");
        setId(menu, UUID.randomUUID());
        MenuCategory category = new MenuCategory(
                menu.getId(), null, "Pastries", "\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a", 1);
        setId(category, UUID.randomUUID());
        MenuItem item = new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), category.getId(), null,
                "Cheese pastry", "\u0645\u0639\u062c\u0646\u0627\u062a \u0627\u0644\u062c\u0628\u0646\u0629",
                "Premium cheese filling", "\u062d\u0634\u0648\u0629 \u062c\u0628\u0646\u0629 \u0641\u0627\u062e\u0631\u0629", null, 12, null);
        setId(item, UUID.randomUUID());
        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(brand));
        when(menus.searchAccessible(brand.getId(), MenuStatus.ACTIVE, null))
                .thenReturn(List.of(menu));
        when(categories.searchAccessible(
                menu.getId(), null, MenuCategoryStatus.ACTIVE, null))
                .thenReturn(List.of(category));
        when(items.searchAccessible(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), null,
                MenuItemStatus.ACTIVE, null))
                .thenReturn(List.of(item));

        PublicMenuCatalogResponse response = service.getBrandMenu("LUQMA", "ar-SA");

        assertThat(response.brand().displayName()).isEqualTo("\u0644\u0642\u0645\u0629");
        assertThat(response.brand().displayDescription())
                .isEqualTo("\u0645\u0639\u062c\u0646\u0627\u062a \u0641\u0627\u062e\u0631\u0629");
        assertThat(response.menus()).singleElement()
                .extracting(menuResponse -> menuResponse.displayName())
                .isEqualTo("\u0627\u0644\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629");
        assertThat(response.categories()).singleElement()
                .extracting(categoryResponse -> categoryResponse.displayName())
                .isEqualTo("\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a");
        assertThat(response.items()).singleElement().satisfies(publicItem -> {
            assertThat(publicItem.displayName()).isEqualTo("\u0645\u0639\u062c\u0646\u0627\u062a \u0627\u0644\u062c\u0628\u0646\u0629");
            assertThat(publicItem.displayDescription())
                    .isEqualTo("\u062d\u0634\u0648\u0629 \u062c\u0628\u0646\u0629 \u0641\u0627\u062e\u0631\u0629");
        });
        assertThat(response.itemDetails()).singleElement().satisfies(detail ->
                assertThat(detail.item().id()).isEqualTo(item.getId()));
    }

    private static Brand brand(String code, String nameEn, String nameAr) throws Exception {
        Brand brand = new Brand(UUID.randomUUID(), nameEn, nameAr, code, BrandType.CLOUD);
        setId(brand, UUID.randomUUID());
        return brand;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
