package com.ikal.ops.menu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.domain.MenuStatus;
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
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.menu.repository.ModifierGroupRepository;
import com.ikal.ops.menu.repository.ModifierRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.repository.OutletRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultMenuPublicQueryServiceTest {
    @Mock private BrandRepository brands;
    @Mock private MenuRepository menus;
    @Mock private MenuCategoryRepository categories;
    @Mock private MenuItemRepository items;
    @Mock private MenuItemPriceRepository prices;
    @Mock private MenuItemModifierGroupRepository itemGroups;
    @Mock private ModifierGroupRepository groups;
    @Mock private ModifierRepository modifiers;
    @Mock private ItemSpecificationRepository specifications;
    @Mock private ItemSpecificationOptionRepository options;
    @Mock private BranchAvailabilityRepository availability;
    @Mock private OutletRepository outlets;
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
                brands, menus, categories, items, prices, itemGroups, groups, modifiers,
                specifications, options, availability, outlets, menuMapper, categoryMapper,
                priceMapper, groupMapper, modifierMapper, specificationMapper,
                optionMapper, availabilityMapper);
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
        when(brands.findPublicActiveBrands()).thenReturn(List.of(luqma));

        assertThat(service.listBrands("ar-SA"))
                .singleElement()
                .satisfies(response -> {
                    assertThat(response.brandCode()).isEqualTo("LUQMA");
                    assertThat(response.nameAr()).isEqualTo("\u0644\u0642\u0645\u0629");
                    assertThat(response.displayName()).isEqualTo("\u0644\u0642\u0645\u0629");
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
