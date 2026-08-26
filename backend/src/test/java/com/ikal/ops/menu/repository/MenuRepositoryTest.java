package com.ikal.ops.menu.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.menu.domain.BranchAvailability;
import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.ItemSpecificationOption;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemClarification;
import com.ikal.ops.menu.domain.MenuItemClarificationType;
import com.ikal.ops.menu.domain.MenuItemModifierGroup;
import com.ikal.ops.menu.domain.MenuItemPrice;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.domain.ModifierGroup;
import com.ikal.ops.menu.domain.ModifierGroupStatus;
import com.ikal.ops.menu.domain.ModifierStatus;
import com.ikal.ops.menu.domain.SpecificationType;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.support.BaseIntegrationTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackageClasses = {
        IkalCompany.class,
        Brand.class,
        Menu.class,
        MenuCategory.class,
        MenuItem.class,
        MenuItemPrice.class,
        ModifierGroup.class,
        Modifier.class,
        MenuItemModifierGroup.class,
        ItemSpecification.class,
        ItemSpecificationOption.class,
        BranchAvailability.class,
        MenuItemClarification.class
})
@EnableJpaRepositories(basePackageClasses = {
        MenuRepository.class,
        MenuCategoryRepository.class,
        MenuItemRepository.class,
        MenuItemPriceRepository.class,
        ModifierGroupRepository.class,
        ModifierRepository.class,
        MenuItemModifierGroupRepository.class,
        ItemSpecificationRepository.class,
        ItemSpecificationOptionRepository.class,
        BranchAvailabilityRepository.class,
        MenuItemClarificationRepository.class
})
@ContextConfiguration(classes = MenuRepositoryTest.TestApplication.class)
class MenuRepositoryTest extends BaseIntegrationTest {

    private final MenuRepository repository;
    private final MenuCategoryRepository categoryRepository;
    private final MenuItemRepository itemRepository;
    private final MenuItemPriceRepository priceRepository;
    private final ModifierGroupRepository modifierGroupRepository;
    private final ModifierRepository modifierRepository;
    private final MenuItemModifierGroupRepository itemModifierGroupRepository;
    private final ItemSpecificationRepository specificationRepository;
    private final ItemSpecificationOptionRepository specificationOptionRepository;
    private final BranchAvailabilityRepository availabilityRepository;
    private final MenuItemClarificationRepository clarificationRepository;
    private final TestEntityManager entityManager;

    @Autowired
    MenuRepositoryTest(
            MenuRepository repository,
            MenuCategoryRepository categoryRepository,
            MenuItemRepository itemRepository,
            MenuItemPriceRepository priceRepository,
            ModifierGroupRepository modifierGroupRepository,
            ModifierRepository modifierRepository,
            MenuItemModifierGroupRepository itemModifierGroupRepository,
            ItemSpecificationRepository specificationRepository,
            ItemSpecificationOptionRepository specificationOptionRepository,
            BranchAvailabilityRepository availabilityRepository,
            MenuItemClarificationRepository clarificationRepository,
            TestEntityManager entityManager) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
        this.itemRepository = itemRepository;
        this.priceRepository = priceRepository;
        this.modifierGroupRepository = modifierGroupRepository;
        this.modifierRepository = modifierRepository;
        this.itemModifierGroupRepository = itemModifierGroupRepository;
        this.specificationRepository = specificationRepository;
        this.specificationOptionRepository = specificationOptionRepository;
        this.availabilityRepository = availabilityRepository;
        this.clarificationRepository = clarificationRepository;
        this.entityManager = entityManager;
    }

    @Test
    void persistsAndSearchesMenusWithinBrandByStatusAndArabicName() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "MENU-A");
        UUID otherBrandId = insertBrand(companyId, "MENU-B");
        Menu main = repository.save(new Menu(brandId, "Main Menu", "القائمة الرئيسية"));
        repository.save(new Menu(brandId, "Delivery", "التوصيل"));
        repository.save(new Menu(otherBrandId, "Other Main", "الرئيسية الأخرى"));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchAccessible(brandId, MenuStatus.ACTIVE, "الرئيسية"))
                .extracting(Menu::getId)
                .containsExactly(main.getId());
        assertThat(repository.findAccessibleById(main.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getBrandId()).isEqualTo(brandId);
                    assertThat(found.getStatus()).isEqualTo(MenuStatus.ACTIVE);
                });
    }

    @Test
    void excludesSoftDeletedMenus() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "MENU-DELETE");
        Menu menu = repository.save(new Menu(brandId, "Seasonal", "موسمية"));
        entityManager.flush();
        menu.markDeleted(menu.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findAccessibleById(menu.getId())).isEmpty();
        assertThat(repository.searchAccessible(brandId, null, null)).isEmpty();
    }

    @Test
    void filtersMenuLifecycleWithinOwningBrandAndOrdersByEnglishName() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "MENU-SCOPE");
        UUID otherBrandId = insertBrand(companyId, "MENU-SCOPE-OTHER");
        Menu breakfast = repository.save(new Menu(
                brandId, "Breakfast", "\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0625\u0641\u0637\u0627\u0631"));
        Menu dinner = repository.save(new Menu(
                brandId, "Dinner", "\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0639\u0634\u0627\u0621"));
        Menu inactive = repository.save(new Menu(
                brandId, "Seasonal", "\u0642\u0627\u0626\u0645\u0629 \u0645\u0648\u0633\u0645\u064a\u0629"));
        inactive.deactivate("Season ended");
        repository.save(inactive);
        repository.save(new Menu(
                otherBrandId, "Breakfast", "\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0625\u0641\u0637\u0627\u0631"));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchAccessible(brandId, MenuStatus.ACTIVE, null))
                .extracting(Menu::getId)
                .containsExactly(breakfast.getId(), dinner.getId());
        assertThat(repository.searchAccessible(brandId, MenuStatus.INACTIVE, null))
                .extracting(Menu::getId)
                .containsExactly(inactive.getId());
        assertThat(repository.searchAccessible(brandId, null, "Breakfast"))
                .extracting(Menu::getId)
                .containsExactly(breakfast.getId());
    }

    @Test
    void searchesBilingualMenuNameUsingRealArabicTextWithinBrand() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "MENU-ARABIC-NAME");
        UUID otherBrandId = insertBrand(companyId, "MENU-ARABIC-NAME-OTHER");
        Menu menu = repository.save(new Menu(
                brandId, "Breakfast Menu", "\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0625\u0641\u0637\u0627\u0631"));
        repository.save(new Menu(
                otherBrandId, "Other Breakfast", "\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0625\u0641\u0637\u0627\u0631"));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchAccessible(
                        brandId, MenuStatus.ACTIVE, "\u0627\u0644\u0625\u0641\u0637\u0627\u0631"))
                .extracting(Menu::getId)
                .containsExactly(menu.getId());
    }

    @Test
    void persistsAndOrdersHierarchicalCategoriesWithinMenu() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "CATEGORY");
        Menu menu = repository.save(new Menu(brandId, "Main", "الرئيسية"));
        MenuCategory root = categoryRepository.save(
                new MenuCategory(menu.getId(), null, "Mains", "الأطباق الرئيسية", 2));
        MenuCategory first = categoryRepository.save(
                new MenuCategory(menu.getId(), root.getId(), "Burgers", "البرغر", 1));
        categoryRepository.save(
                new MenuCategory(menu.getId(), root.getId(), "Sandwiches", "السندويشات", 3));
        entityManager.flush();
        entityManager.clear();

        assertThat(categoryRepository.searchAccessible(
                        menu.getId(), root.getId(), MenuCategoryStatus.ACTIVE, null))
                .extracting(MenuCategory::getId)
                .startsWith(first.getId());
        assertThat(categoryRepository.searchAccessible(
                        menu.getId(), null, MenuCategoryStatus.ACTIVE, "برغر"))
                .extracting(MenuCategory::getId)
                .containsExactly(first.getId());
    }

    @Test
    void persistsAndSearchesMenuItemsWithinCompanyBrandMenuAndCategory() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "ITEM");
        Menu menu = repository.save(new Menu(brandId, "Main", "Main Arabic"));
        MenuCategory category = categoryRepository.save(
                new MenuCategory(menu.getId(), null, "Burgers", "Burgers Arabic", 1));
        MenuItem item = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Classic Burger",
                "Classic Burger Arabic",
                "Beef burger",
                "Beef burger Arabic",
                null,
                10,
                null));
        entityManager.flush();
        entityManager.clear();

        assertThat(itemRepository.searchAccessible(
                        companyId,
                        brandId,
                        menu.getId(),
                        category.getId(),
                        MenuItemStatus.ACTIVE,
                        "Classic"))
                .extracting(MenuItem::getId)
                .containsExactly(item.getId());
        assertThat(itemRepository.findAccessibleById(item.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getProductId()).isNull();
                    assertThat(found.getBrandId()).isEqualTo(brandId);
                    assertThat(found.getMenuCategoryId()).isEqualTo(category.getId());
                });
    }

    @Test
    void searchesArabicMenuItemsAcrossAlefDiacriticsTatweelAndDescription() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "ARABIC-SEARCH");
        UUID otherBrandId = insertBrand(companyId, "ARABIC-SEARCH-OTHER");
        Menu menu = repository.save(new Menu(
                brandId, "Main", "\u0627\u0644\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629"));
        MenuCategory category = categoryRepository.save(new MenuCategory(
                menu.getId(), null, "Mains",
                "\u0627\u0644\u0623\u0637\u0628\u0627\u0642 \u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629", 1));
        MenuItem stew = itemRepository.save(new MenuItem(
                companyId, brandId, menu.getId(), category.getId(), null,
                "Chicken stew",
                "\u0625\u0650\u062f\u064e\u0627\u0645 \u0627\u0644\u0640\u062f\u064e\u0651\u062c\u064e\u0627\u062c",
                "Traditional Saudi stew",
                "\u0648\u064e\u062c\u0652\u0628\u064e\u0629 \u0633\u064e\u0639\u064f\u0648\u062f\u0650\u064a\u064e\u0651\u0629 "
                        + "\u062a\u064e\u0642\u0652\u0644\u0650\u064a\u062f\u0650\u064a\u064e\u0651\u0629",
                null, 20, null));
        Menu otherMenu = repository.save(new Menu(
                otherBrandId, "Other", "\u0642\u0627\u0626\u0645\u0629 \u0623\u062e\u0631\u0649"));
        MenuCategory otherCategory = categoryRepository.save(new MenuCategory(
                otherMenu.getId(), null, "Mains", "\u0623\u0637\u0628\u0627\u0642", 1));
        itemRepository.save(new MenuItem(
                companyId, otherBrandId, otherMenu.getId(), otherCategory.getId(), null,
                "Other stew", "\u0627\u062f\u0627\u0645 \u0627\u0644\u062f\u062c\u0627\u062c", "Other", "\u0622\u062e\u0631",
                null, 10, null));
        entityManager.flush();
        entityManager.clear();

        assertThat(itemRepository.searchAccessible(
                        companyId, brandId, menu.getId(), null,
                        MenuItemStatus.ACTIVE, "\u0627\u062f\u0627\u0645 \u0627\u0644\u062f\u062c\u0627\u062c"))
                .extracting(MenuItem::getId)
                .containsExactly(stew.getId());
        assertThat(itemRepository.searchAccessible(
                        companyId, brandId, menu.getId(), null,
                        MenuItemStatus.ACTIVE, "\u0648\u062c\u0628\u0629 \u0633\u0639\u0648\u062f\u064a\u0629"))
                .extracting(MenuItem::getId)
                .containsExactly(stew.getId());
    }

    @Test
    void refreshesArabicMenuSearchIndexWhenDisplayContentChanges() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "ARABIC-RENAME");
        Menu menu = repository.save(new Menu(
                brandId, "Main", "\u0627\u0644\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629"));
        MenuCategory category = categoryRepository.save(new MenuCategory(
                menu.getId(), null, "Drinks", "\u0627\u0644\u0645\u0634\u0631\u0648\u0628\u0627\u062a", 1));
        MenuItem item = itemRepository.save(new MenuItem(
                companyId, brandId, menu.getId(), category.getId(), null,
                "Tea", "\u0634\u0627\u064a", "Hot drink", "\u0645\u0634\u0631\u0648\u0628 \u0633\u0627\u062e\u0646",
                null, 5, null));
        entityManager.flush();

        item.updateDisplay(
                "Saudi coffee",
                "\u0642\u064e\u0647\u0652\u0648\u064e\u0629 \u0633\u064e\u0639\u064f\u0648\u062f\u0650\u064a\u064e\u0651\u0629",
                "Traditional coffee", "\u0642\u0647\u0648\u0629 \u062a\u0642\u0644\u064a\u062f\u064a\u0629", null);
        itemRepository.save(item);
        entityManager.flush();
        entityManager.clear();

        assertThat(itemRepository.searchAccessible(
                        companyId, brandId, menu.getId(), null,
                        MenuItemStatus.ACTIVE, "\u0642\u0647\u0648\u0629 \u0633\u0639\u0648\u062f\u064a\u0629"))
                .extracting(MenuItem::getId)
                .containsExactly(item.getId());
        assertThat(itemRepository.searchAccessible(
                        companyId, brandId, menu.getId(), null,
                        MenuItemStatus.ACTIVE, "\u0634\u0627\u064a"))
                .isEmpty();
    }

    @Test
    void exposesSameProductAsDistinctMenuItemsUnderDifferentBrands() {
        UUID companyId = insertCompany();
        UUID productId = insertProduct(companyId);
        UUID firstBrandId = insertBrand(companyId, "SHARED-PRODUCT-A");
        UUID secondBrandId = insertBrand(companyId, "SHARED-PRODUCT-B");
        Menu firstMenu = repository.save(new Menu(firstBrandId, "First menu", "First menu Arabic"));
        Menu secondMenu = repository.save(new Menu(secondBrandId, "Second menu", "Second menu Arabic"));
        MenuCategory firstCategory = categoryRepository.save(
                new MenuCategory(firstMenu.getId(), null, "Mains", "Mains Arabic", 1));
        MenuCategory secondCategory = categoryRepository.save(
                new MenuCategory(secondMenu.getId(), null, "Specials", "Specials Arabic", 1));

        MenuItem firstPresentation = itemRepository.save(new MenuItem(
                companyId,
                firstBrandId,
                firstMenu.getId(),
                firstCategory.getId(),
                productId,
                "Classic chicken",
                "\u062f\u062c\u0627\u062c \u0643\u0644\u0627\u0633\u064a\u0643\u064a",
                "Traditional presentation",
                "\u062a\u0642\u062f\u064a\u0645 \u062a\u0642\u0644\u064a\u062f\u064a",
                null,
                15,
                null));
        MenuItem secondPresentation = itemRepository.save(new MenuItem(
                companyId,
                secondBrandId,
                secondMenu.getId(),
                secondCategory.getId(),
                productId,
                "Premium chicken",
                "\u062f\u062c\u0627\u062c \u0641\u0627\u062e\u0631",
                "Premium brand presentation",
                "\u062a\u0642\u062f\u064a\u0645 \u0641\u0627\u062e\u0631",
                null,
                12,
                null));
        entityManager.flush();
        entityManager.clear();

        assertThat(itemRepository.findAccessibleById(firstPresentation.getId()))
                .get()
                .satisfies(item -> {
                    assertThat(item.getProductId()).isEqualTo(productId);
                    assertThat(item.getBrandId()).isEqualTo(firstBrandId);
                    assertThat(item.getDisplayNameEn()).isEqualTo("Classic chicken");
                    assertThat(item.getEstimatedPrepMinutes()).isEqualTo(15);
                });
        assertThat(itemRepository.findAccessibleById(secondPresentation.getId()))
                .get()
                .satisfies(item -> {
                    assertThat(item.getProductId()).isEqualTo(productId);
                    assertThat(item.getBrandId()).isEqualTo(secondBrandId);
                    assertThat(item.getDisplayNameEn()).isEqualTo("Premium chicken");
                    assertThat(item.getEstimatedPrepMinutes()).isEqualTo(12);
                });
        assertThat(itemRepository.searchAccessible(
                        companyId, firstBrandId, firstMenu.getId(), null, MenuItemStatus.ACTIVE, null))
                .extracting(MenuItem::getId)
                .containsExactly(firstPresentation.getId());
        assertThat(itemRepository.searchAccessible(
                        companyId, secondBrandId, secondMenu.getId(), null, MenuItemStatus.ACTIVE, null))
                .extracting(MenuItem::getId)
                .containsExactly(secondPresentation.getId());
    }

    @Test
    void keepsLuqmaPricingAndPresentationSeparateFromCheesyPal() {
        UUID companyId = insertCompany();
        UUID sharedProductId = insertProduct(companyId);
        UUID cheesyPalBrandId = insertBrand(companyId, "CHEESYPAL-SHARED-BURGER");
        UUID luqmaBrandId = insertBrand(companyId, "LUQMA-SHARED-BURGER");
        entityManager.getEntityManager()
                .createNativeQuery("""
                        UPDATE brands
                        SET name_en = CASE WHEN id = :cheesyPalId THEN 'CheesyPal' ELSE 'Luqma' END
                        WHERE id IN (:cheesyPalId, :luqmaId)
                        """)
                .setParameter("cheesyPalId", cheesyPalBrandId)
                .setParameter("luqmaId", luqmaBrandId)
                .executeUpdate();
        Menu cheesyPalMenu = repository.save(new Menu(
                cheesyPalBrandId, "Burgers", "\u0627\u0644\u0628\u0631\u063a\u0631"));
        Menu luqmaMenu = repository.save(new Menu(
                luqmaBrandId, "Premium burgers", "\u0627\u0644\u0628\u0631\u063a\u0631 \u0627\u0644\u0641\u0627\u062e\u0631"));
        MenuCategory cheesyPalCategory = categoryRepository.save(new MenuCategory(
                cheesyPalMenu.getId(), null, "Cheese burgers", "\u0628\u0631\u063a\u0631 \u0627\u0644\u062c\u0628\u0646", 1));
        MenuCategory luqmaCategory = categoryRepository.save(new MenuCategory(
                luqmaMenu.getId(), null, "Signature burgers", "\u0627\u0644\u0628\u0631\u063a\u0631 \u0627\u0644\u0645\u0645\u064a\u0632", 1));
        MenuItem cheesyPalItem = itemRepository.save(new MenuItem(
                companyId,
                cheesyPalBrandId,
                cheesyPalMenu.getId(),
                cheesyPalCategory.getId(),
                sharedProductId,
                "Classic Cheeseburger",
                "\u062a\u0634\u064a\u0632 \u0628\u0631\u063a\u0631 \u0643\u0644\u0627\u0633\u064a\u0643",
                "Casual cheeseburger",
                "\u062a\u0634\u064a\u0632 \u0628\u0631\u063a\u0631 \u0643\u0627\u062c\u0648\u0627\u0644",
                "menu/cheesypal/classic-cheeseburger.webp",
                10,
                null));
        MenuItem luqmaItem = itemRepository.save(new MenuItem(
                companyId,
                luqmaBrandId,
                luqmaMenu.getId(),
                luqmaCategory.getId(),
                sharedProductId,
                "Luqma Signature Burger",
                "\u0628\u0631\u063a\u0631 \u0644\u0642\u0645\u0629 \u0627\u0644\u0645\u0645\u064a\u0632",
                "Premium burger presentation",
                "\u062a\u0642\u062f\u064a\u0645 \u0628\u0631\u063a\u0631 \u0641\u0627\u062e\u0631",
                "menu/luqma/signature-burger.webp",
                14,
                null));
        LocalDate validFrom = LocalDate.of(2026, 7, 13);
        MenuItemPrice cheesyPalPrice = priceRepository.save(new MenuItemPrice(
                cheesyPalItem.getId(), null, null, new BigDecimal("24.0000"),
                "SAR", true, validFrom, null));
        MenuItemPrice luqmaPrice = priceRepository.save(new MenuItemPrice(
                luqmaItem.getId(), null, null, new BigDecimal("39.0000"),
                "SAR", true, validFrom, null));
        entityManager.flush();
        entityManager.clear();

        assertThat(itemRepository.findAccessibleById(cheesyPalItem.getId()))
                .get()
                .satisfies(item -> {
                    assertThat(item.getProductId()).isEqualTo(sharedProductId);
                    assertThat(item.getBrandId()).isEqualTo(cheesyPalBrandId);
                    assertThat(item.getDisplayNameEn()).isEqualTo("Classic Cheeseburger");
                    assertThat(item.getImageFileId())
                            .isEqualTo("menu/cheesypal/classic-cheeseburger.webp");
                });
        assertThat(itemRepository.findAccessibleById(luqmaItem.getId()))
                .get()
                .satisfies(item -> {
                    assertThat(item.getProductId()).isEqualTo(sharedProductId);
                    assertThat(item.getBrandId()).isEqualTo(luqmaBrandId);
                    assertThat(item.getDisplayNameEn()).isEqualTo("Luqma Signature Burger");
                    assertThat(item.getImageFileId())
                            .isEqualTo("menu/luqma/signature-burger.webp");
                });
        assertThat(priceRepository.findEffectiveCandidates(
                        cheesyPalItem.getId(), UUID.randomUUID(), UUID.randomUUID(), validFrom))
                .extracting(MenuItemPrice::getId)
                .containsExactly(cheesyPalPrice.getId());
        assertThat(priceRepository.findEffectiveCandidates(
                        luqmaItem.getId(), UUID.randomUUID(), UUID.randomUUID(), validFrom))
                .extracting(MenuItemPrice::getId)
                .containsExactly(luqmaPrice.getId());
        assertThat(cheesyPalPrice.getPrice()).isEqualByComparingTo("24.0000");
        assertThat(luqmaPrice.getPrice()).isEqualByComparingTo("39.0000");
    }

    @Test
    void supportsLuqmaPastriesSweetsDrinksAndPremiumPresentation() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "LUQMA-PREMIUM-MENU");
        entityManager.getEntityManager()
                .createNativeQuery("""
                        UPDATE brands
                        SET name_en = 'Luqma', name_ar = '\u0644\u0642\u0645\u0629'
                        WHERE id = :brandId
                        """)
                .setParameter("brandId", brandId)
                .executeUpdate();
        Menu menu = repository.save(new Menu(
                brandId,
                "Luqma Premium Menu",
                "\u0642\u0627\u0626\u0645\u0629 \u0644\u0642\u0645\u0629 \u0627\u0644\u0641\u0627\u062e\u0631\u0629"));
        MenuCategory pastries = categoryRepository.save(new MenuCategory(
                menu.getId(), null, "Pastries", "\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a", 1));
        MenuCategory sweets = categoryRepository.save(new MenuCategory(
                menu.getId(), null, "Sweets", "\u0627\u0644\u062d\u0644\u0648\u064a\u0627\u062a", 2));
        MenuCategory drinks = categoryRepository.save(new MenuCategory(
                menu.getId(), null, "Drinks", "\u0627\u0644\u0645\u0634\u0631\u0648\u0628\u0627\u062a", 3));
        MenuItem pastry = itemRepository.save(new MenuItem(
                companyId, brandId, menu.getId(), pastries.getId(), null,
                "Premium Turkish Cheese Pastry",
                "\u0641\u0637\u064a\u0631\u0629 \u062a\u0631\u0643\u064a\u0629 \u0641\u0627\u062e\u0631\u0629 \u0628\u0627\u0644\u062c\u0628\u0646",
                "Oven-baked pastry with a polished Luqma presentation",
                "\u0645\u0639\u062c\u0646\u0627\u062a \u0645\u062e\u0628\u0648\u0632\u0629 \u0628\u062a\u0642\u062f\u064a\u0645 \u0644\u0642\u0645\u0629 \u0627\u0644\u0641\u0627\u062e\u0631",
                "menu/luqma/premium-turkish-cheese-pastry.webp", 18, null));
        MenuItem sweet = itemRepository.save(new MenuItem(
                companyId, brandId, menu.getId(), sweets.getId(), null,
                "Signature Pistachio Sweet",
                "\u062d\u0644\u0649 \u0627\u0644\u0641\u0633\u062a\u0642 \u0627\u0644\u0645\u0645\u064a\u0632",
                "Premium pistachio dessert",
                "\u062d\u0644\u0649 \u0641\u0627\u062e\u0631 \u0628\u0627\u0644\u0641\u0633\u062a\u0642",
                "menu/luqma/signature-pistachio-sweet.webp", 8, null));
        MenuItem drink = itemRepository.save(new MenuItem(
                companyId, brandId, menu.getId(), drinks.getId(), null,
                "Luqma Signature Tea",
                "\u0634\u0627\u064a \u0644\u0642\u0645\u0629 \u0627\u0644\u0645\u0645\u064a\u0632",
                "Premium aromatic tea",
                "\u0634\u0627\u064a \u0639\u0637\u0631\u064a \u0641\u0627\u062e\u0631",
                "menu/luqma/signature-tea.webp", 5, null));
        entityManager.flush();
        entityManager.clear();

        assertThat(categoryRepository.searchAccessible(
                        menu.getId(), null, MenuCategoryStatus.ACTIVE, null))
                .extracting(MenuCategory::getId)
                .containsExactly(pastries.getId(), sweets.getId(), drinks.getId());
        assertThat(itemRepository.searchAccessible(
                        companyId, brandId, menu.getId(), pastries.getId(),
                        MenuItemStatus.ACTIVE, "\u0641\u0637\u064a\u0631\u0629"))
                .extracting(MenuItem::getId)
                .containsExactly(pastry.getId());
        assertThat(itemRepository.searchAccessible(
                        companyId, brandId, menu.getId(), sweets.getId(),
                        MenuItemStatus.ACTIVE, "\u0627\u0644\u0641\u0633\u062a\u0642"))
                .extracting(MenuItem::getId)
                .containsExactly(sweet.getId());
        assertThat(itemRepository.searchAccessible(
                        companyId, brandId, menu.getId(), drinks.getId(),
                        MenuItemStatus.ACTIVE, "\u0634\u0627\u064a"))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.getId()).isEqualTo(drink.getId());
                    assertThat(item.getDescriptionAr()).contains("\u0641\u0627\u062e\u0631");
                    assertThat(item.getImageFileId()).startsWith("menu/luqma/");
                });
    }

    @Test
    void keepsShHalaDuplicateCandidatesSeparateAfterClarification() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "SH-HALA-CLARIFICATION");
        entityManager.getEntityManager()
                .createNativeQuery("""
                        UPDATE brands
                        SET name_en = 'SH''Hala', name_ar = '\u0634\u0647\u0627\u0644\u0629'
                        WHERE id = :brandId
                        """)
                .setParameter("brandId", brandId)
                .executeUpdate();
        Menu menu = repository.save(new Menu(brandId, "Drinks", "Drinks Arabic"));
        MenuCategory coffee = categoryRepository.save(
                new MenuCategory(menu.getId(), null, "Coffee", "Coffee Arabic", 1));
        MenuItem americano = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                coffee.getId(),
                null,
                "Americano Coffee",
                "\u0642\u0647\u0648\u0629 \u0623\u0645\u0631\u064a\u0643\u0627\u0646\u0648",
                "Espresso with water",
                "\u0625\u0633\u0628\u0631\u064a\u0633\u0648 \u0645\u0639 \u0627\u0644\u0645\u0627\u0621",
                null,
                4,
                null));
        MenuItem americanCoffee = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                coffee.getId(),
                null,
                "American Coffee",
                "\u0642\u0647\u0648\u0629 \u0623\u0645\u0631\u064a\u0643\u064a\u0629",
                "Coffee requiring identity review",
                "\u0642\u0647\u0648\u0629 \u062a\u062d\u062a\u0627\u062c \u0645\u0631\u0627\u062c\u0639\u0629",
                null,
                5,
                null));
        MenuItemClarification clarification = clarificationRepository.save(
                new MenuItemClarification(
                        americano.getId(),
                        americanCoffee.getId(),
                        null,
                        null,
                        MenuItemClarificationType.DUPLICATE,
                        "SH'Hala admin clarification; no automatic merge"));
        entityManager.flush();
        entityManager.clear();

        assertThat(clarificationRepository.findAccessibleByMenuItemId(americano.getId()))
                .extracting(MenuItemClarification::getId)
                .containsExactly(clarification.getId());
        assertThat(itemRepository.findAccessibleById(americano.getId()))
                .get()
                .extracting(MenuItem::getStatus)
                .isEqualTo(MenuItemStatus.ACTIVE);
        assertThat(itemRepository.findAccessibleById(americanCoffee.getId()))
                .get()
                .satisfies(item -> {
                    assertThat(item.getStatus()).isEqualTo(MenuItemStatus.ACTIVE);
                    assertThat(item.getDisplayNameEn()).isEqualTo("American Coffee");
                });
        assertThat(americano.getId()).isNotEqualTo(americanCoffee.getId());
    }

    @Test
    void persistsAndFindsEffectiveGlobalMenuItemPriceForOutletAndChannel() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "PRICE");
        Menu menu = repository.save(new Menu(brandId, "Main", "Main Arabic"));
        MenuCategory category = categoryRepository.save(
                new MenuCategory(menu.getId(), null, "Mains", "Mains Arabic", 1));
        MenuItem item = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Meal",
                "Meal Arabic",
                "Complete meal",
                "Complete meal Arabic",
                null,
                12,
                null));
        LocalDate effectiveDate = LocalDate.of(2026, 7, 13);
        MenuItemPrice globalPrice = priceRepository.save(new MenuItemPrice(
                item.getId(),
                null,
                null,
                new BigDecimal("39.0000"),
                "SAR",
                true,
                effectiveDate.minusDays(1),
                null));
        entityManager.flush();
        entityManager.clear();

        assertThat(priceRepository.findEffectiveCandidates(
                        item.getId(), UUID.randomUUID(), UUID.randomUUID(), effectiveDate))
                .extracting(MenuItemPrice::getId)
                .containsExactly(globalPrice.getId());
        assertThat(priceRepository.findAccessibleById(globalPrice.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getPrice()).isEqualByComparingTo("39.0000");
                    assertThat(found.getCurrency()).isEqualTo("SAR");
                    assertThat(found.isTaxIncluded()).isTrue();
                });
    }

    @Test
    void persistsAndSearchesModifierGroupsWithinBrand() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "MODIFIER");
        UUID otherBrandId = insertBrand(companyId, "OTHER-MODIFIER");
        ModifierGroup sauces = modifierGroupRepository.save(new ModifierGroup(
                brandId,
                "Sauces",
                "\u0627\u0644\u0635\u0644\u0635\u0627\u062a",
                false,
                0,
                3));
        modifierGroupRepository.save(new ModifierGroup(
                otherBrandId,
                "Other sauces",
                "\u0635\u0644\u0635\u0627\u062a \u0623\u062e\u0631\u0649",
                false,
                0,
                2));
        entityManager.flush();
        entityManager.clear();

        assertThat(modifierGroupRepository.searchAccessible(
                        brandId, ModifierGroupStatus.ACTIVE, "\u0635\u0644\u0635\u0627\u062a"))
                .extracting(ModifierGroup::getId)
                .containsExactly(sauces.getId());
        assertThat(modifierGroupRepository.findAccessibleById(sauces.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getBrandId()).isEqualTo(brandId);
                    assertThat(found.getMaxSelections()).isEqualTo(3);
                });
    }

    @Test
    void persistsAndSearchesModifiersWithinOwningGroup() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "MODIFIER-OPTION");
        ModifierGroup sauces = modifierGroupRepository.save(new ModifierGroup(
                brandId, "Sauces", "\u0627\u0644\u0635\u0644\u0635\u0627\u062a", false, 0, 3));
        ModifierGroup sizes = modifierGroupRepository.save(new ModifierGroup(
                brandId, "Sizes", "\u0627\u0644\u0623\u062d\u062c\u0627\u0645", true, 1, 1));
        Modifier spicy = modifierRepository.save(new Modifier(
                sauces.getId(),
                "Spicy sauce",
                "\u0635\u0644\u0635\u0629 \u062d\u0627\u0631\u0629",
                new BigDecimal("1.5000")));
        modifierRepository.save(new Modifier(
                sizes.getId(), "Large", "\u0643\u0628\u064a\u0631", new BigDecimal("4.0000")));
        entityManager.flush();
        entityManager.clear();

        assertThat(modifierRepository.searchAccessible(
                        sauces.getId(), ModifierStatus.ACTIVE, "\u062d\u0627\u0631\u0629"))
                .extracting(Modifier::getId)
                .containsExactly(spicy.getId());
        assertThat(modifierRepository.findAccessibleById(spicy.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getModifierGroupId()).isEqualTo(sauces.getId());
                    assertThat(found.getPriceDelta()).isEqualByComparingTo("1.5000");
                });
    }

    @Test
    void persistsAndOrdersModifierGroupAssignmentsForMenuItem() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "ITEM-MODIFIER-GROUP");
        Menu menu = repository.save(new Menu(brandId, "Main", "Main Arabic"));
        MenuCategory category = categoryRepository.save(
                new MenuCategory(menu.getId(), null, "Mains", "Mains Arabic", 1));
        MenuItem item = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Burger",
                "Burger Arabic",
                "Beef burger",
                "Beef burger Arabic",
                null,
                10,
                null));
        ModifierGroup sauces = modifierGroupRepository.save(new ModifierGroup(
                brandId, "Sauces", "Sauces Arabic", false, 0, 3));
        ModifierGroup size = modifierGroupRepository.save(new ModifierGroup(
                brandId, "Size", "Size Arabic", true, 1, 1));
        MenuItemModifierGroup second = itemModifierGroupRepository.save(
                new MenuItemModifierGroup(item.getId(), sauces.getId(), 2));
        MenuItemModifierGroup first = itemModifierGroupRepository.save(
                new MenuItemModifierGroup(item.getId(), size.getId(), 1));
        entityManager.flush();
        entityManager.clear();

        assertThat(itemModifierGroupRepository.findAccessibleByMenuItemId(item.getId()))
                .extracting(MenuItemModifierGroup::getId)
                .containsExactly(first.getId(), second.getId());
        assertThat(itemModifierGroupRepository.findAccessibleByMenuItemIdAndModifierGroupId(
                        item.getId(), sauces.getId()))
                .get()
                .extracting(MenuItemModifierGroup::getSortOrder)
                .isEqualTo(2);
    }

    @Test
    void persistsAndSearchesSpecificationsWithinMenuItem() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "SPECIFICATION");
        Menu menu = repository.save(new Menu(brandId, "Main", "Main Arabic"));
        MenuCategory category = categoryRepository.save(
                new MenuCategory(menu.getId(), null, "Drinks", "Drinks Arabic", 1));
        MenuItem item = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Tea",
                "Tea Arabic",
                "Fresh tea",
                "Fresh tea Arabic",
                null,
                5,
                null));
        ItemSpecification sweetness = specificationRepository.save(new ItemSpecification(
                item.getId(),
                "Sweetness",
                "\u0645\u0633\u062a\u0648\u0649 \u0627\u0644\u062d\u0644\u0627\u0648\u0629",
                SpecificationType.SWEETNESS_LEVEL,
                true));
        specificationRepository.save(new ItemSpecification(
                item.getId(),
                "Temperature",
                "\u062f\u0631\u062c\u0629 \u0627\u0644\u062d\u0631\u0627\u0631\u0629",
                SpecificationType.TEMPERATURE,
                false));
        entityManager.flush();
        entityManager.clear();

        assertThat(specificationRepository.searchAccessible(
                        item.getId(),
                        SpecificationType.SWEETNESS_LEVEL,
                        "\u0627\u0644\u062d\u0644\u0627\u0648\u0629"))
                .extracting(ItemSpecification::getId)
                .containsExactly(sweetness.getId());
        assertThat(specificationRepository.findAccessibleById(sweetness.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getMenuItemId()).isEqualTo(item.getId());
                    assertThat(found.isRequired()).isTrue();
                });
    }

    @Test
    void persistsOrdersAndFindsDefaultSpecificationOptions() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "SPECIFICATION-OPTION");
        Menu menu = repository.save(new Menu(brandId, "Main", "Main Arabic"));
        MenuCategory category = categoryRepository.save(
                new MenuCategory(menu.getId(), null, "Drinks", "Drinks Arabic", 1));
        MenuItem item = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Coffee",
                "Coffee Arabic",
                "Fresh coffee",
                "Fresh coffee Arabic",
                null,
                5,
                null));
        ItemSpecification size = specificationRepository.save(new ItemSpecification(
                item.getId(), "Size", "\u0627\u0644\u062d\u062c\u0645", SpecificationType.SIZE, true));
        ItemSpecificationOption large = specificationOptionRepository.save(
                new ItemSpecificationOption(
                        size.getId(),
                        "Large",
                        "\u0643\u0628\u064a\u0631",
                        new BigDecimal("4.0000"),
                        2,
                        false));
        ItemSpecificationOption medium = specificationOptionRepository.save(
                new ItemSpecificationOption(
                        size.getId(),
                        "Medium",
                        "\u0645\u062a\u0648\u0633\u0637",
                        BigDecimal.ZERO,
                        1,
                        true));
        entityManager.flush();
        entityManager.clear();

        assertThat(specificationOptionRepository.searchAccessible(size.getId(), null))
                .extracting(ItemSpecificationOption::getId)
                .containsExactly(medium.getId(), large.getId());
        assertThat(specificationOptionRepository.searchAccessible(
                        size.getId(), "\u0643\u0628\u064a\u0631"))
                .extracting(ItemSpecificationOption::getId)
                .containsExactly(large.getId());
        assertThat(specificationOptionRepository.findAccessibleDefault(size.getId()))
                .get()
                .extracting(ItemSpecificationOption::getId)
                .isEqualTo(medium.getId());
    }

    @Test
    void supportsShababIndividualAndFamilySizeOptionsAsData() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "SHABAB-FAMILY-SIZE");
        entityManager.getEntityManager()
                .createNativeQuery("""
                        UPDATE brands
                        SET name_en = 'SHabab', name_ar = '\u0634\u0628\u0627\u0628'
                        WHERE id = :brandId
                        """)
                .setParameter("brandId", brandId)
                .executeUpdate();
        Menu menu = repository.save(new Menu(
                brandId, "Traditional meals", "\u0627\u0644\u0648\u062c\u0628\u0627\u062a \u0627\u0644\u062a\u0642\u0644\u064a\u062f\u064a\u0629"));
        MenuCategory category = categoryRepository.save(new MenuCategory(
                menu.getId(), null, "Kabsa", "\u0627\u0644\u0643\u0628\u0633\u0629", 1));
        MenuItem kabsa = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Chicken Kabsa",
                "\u0643\u0628\u0633\u0629 \u062f\u062c\u0627\u062c",
                "Traditional chicken and rice meal",
                "\u0648\u062c\u0628\u0629 \u062f\u062c\u0627\u062c \u0648\u0623\u0631\u0632 \u062a\u0642\u0644\u064a\u062f\u064a\u0629",
                null,
                25,
                null));
        ItemSpecification servingSize = specificationRepository.save(new ItemSpecification(
                kabsa.getId(),
                "Serving size",
                "\u062d\u062c\u0645 \u0627\u0644\u0648\u062c\u0628\u0629",
                SpecificationType.SIZE,
                true));
        ItemSpecificationOption individual = specificationOptionRepository.save(
                new ItemSpecificationOption(
                        servingSize.getId(),
                        "Individual",
                        "\u0641\u0631\u062f\u064a",
                        BigDecimal.ZERO,
                        1,
                        true));
        ItemSpecificationOption family = specificationOptionRepository.save(
                new ItemSpecificationOption(
                        servingSize.getId(),
                        "Family size",
                        "\u062d\u062c\u0645 \u0639\u0627\u0626\u0644\u064a",
                        new BigDecimal("75.0000"),
                        2,
                        false));
        entityManager.flush();
        entityManager.clear();

        assertThat(specificationRepository.searchAccessible(
                        kabsa.getId(), SpecificationType.SIZE, null))
                .extracting(ItemSpecification::getId)
                .containsExactly(servingSize.getId());
        assertThat(specificationOptionRepository.searchAccessible(servingSize.getId(), null))
                .extracting(ItemSpecificationOption::getId)
                .containsExactly(individual.getId(), family.getId());
        assertThat(specificationOptionRepository.findAccessibleById(family.getId()))
                .get()
                .satisfies(option -> {
                    assertThat(option.getNameAr()).isEqualTo("\u062d\u062c\u0645 \u0639\u0627\u0626\u0644\u064a");
                    assertThat(option.getPriceDelta()).isEqualByComparingTo("75.0000");
                    assertThat(option.isDefaultOption()).isFalse();
                });
    }

    @Test
    void supportsShababMeatTypeOptionsAsBilingualData() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "SHABAB-MEAT-TYPE");
        entityManager.getEntityManager()
                .createNativeQuery("""
                        UPDATE brands
                        SET name_en = 'SHabab', name_ar = '\u0634\u0628\u0627\u0628'
                        WHERE id = :brandId
                        """)
                .setParameter("brandId", brandId)
                .executeUpdate();
        Menu menu = repository.save(new Menu(
                brandId, "Traditional meals", "\u0627\u0644\u0648\u062c\u0628\u0627\u062a \u0627\u0644\u062a\u0642\u0644\u064a\u062f\u064a\u0629"));
        MenuCategory category = categoryRepository.save(new MenuCategory(
                menu.getId(), null, "Kabsa", "\u0627\u0644\u0643\u0628\u0633\u0629", 1));
        MenuItem kabsa = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Kabsa",
                "\u0643\u0628\u0633\u0629",
                "Traditional rice and meat meal",
                "\u0648\u062c\u0628\u0629 \u0623\u0631\u0632 \u0648\u0644\u062d\u0645 \u062a\u0642\u0644\u064a\u062f\u064a\u0629",
                null,
                30,
                null));
        ItemSpecification meatType = specificationRepository.save(new ItemSpecification(
                kabsa.getId(),
                "Meat type",
                "\u0646\u0648\u0639 \u0627\u0644\u0644\u062d\u0645",
                SpecificationType.MEAT_TYPE,
                true));
        ItemSpecificationOption chicken = specificationOptionRepository.save(
                new ItemSpecificationOption(
                        meatType.getId(),
                        "Chicken",
                        "\u062f\u062c\u0627\u062c",
                        BigDecimal.ZERO,
                        1,
                        true));
        ItemSpecificationOption camel = specificationOptionRepository.save(
                new ItemSpecificationOption(
                        meatType.getId(),
                        "Camel meat",
                        "\u0644\u062d\u0645 \u062d\u0627\u0634\u064a",
                        new BigDecimal("30.0000"),
                        2,
                        false));
        entityManager.flush();
        entityManager.clear();

        assertThat(specificationRepository.searchAccessible(
                        kabsa.getId(), SpecificationType.MEAT_TYPE, null))
                .extracting(ItemSpecification::getId)
                .containsExactly(meatType.getId());
        assertThat(specificationOptionRepository.searchAccessible(meatType.getId(), null))
                .extracting(ItemSpecificationOption::getId)
                .containsExactly(chicken.getId(), camel.getId());
        assertThat(specificationOptionRepository.searchAccessible(
                        meatType.getId(), "\u062d\u0627\u0634\u064a"))
                .extracting(ItemSpecificationOption::getId)
                .containsExactly(camel.getId());
        assertThat(specificationOptionRepository.findAccessibleDefault(meatType.getId()))
                .get()
                .extracting(ItemSpecificationOption::getId)
                .isEqualTo(chicken.getId());
    }

    @Test
    void supportsShababRiceOptionsAsBilingualData() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "SHABAB-RICE-TYPE");
        entityManager.getEntityManager()
                .createNativeQuery("""
                        UPDATE brands
                        SET name_en = 'SHabab', name_ar = '\u0634\u0628\u0627\u0628'
                        WHERE id = :brandId
                        """)
                .setParameter("brandId", brandId)
                .executeUpdate();
        Menu menu = repository.save(new Menu(
                brandId, "Traditional meals", "\u0627\u0644\u0648\u062c\u0628\u0627\u062a \u0627\u0644\u062a\u0642\u0644\u064a\u062f\u064a\u0629"));
        MenuCategory category = categoryRepository.save(new MenuCategory(
                menu.getId(), null, "Kabsa", "\u0627\u0644\u0643\u0628\u0633\u0629", 1));
        MenuItem kabsa = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Chicken Kabsa",
                "\u0643\u0628\u0633\u0629 \u062f\u062c\u0627\u062c",
                "Traditional rice meal",
                "\u0648\u062c\u0628\u0629 \u0623\u0631\u0632 \u062a\u0642\u0644\u064a\u062f\u064a\u0629",
                null,
                30,
                null));
        ItemSpecification riceType = specificationRepository.save(new ItemSpecification(
                kabsa.getId(),
                "Rice type",
                "\u0646\u0648\u0639 \u0627\u0644\u0623\u0631\u0632",
                SpecificationType.RICE_TYPE,
                true));
        ItemSpecificationOption basmati = specificationOptionRepository.save(
                new ItemSpecificationOption(
                        riceType.getId(),
                        "Basmati rice",
                        "\u0623\u0631\u0632 \u0628\u0633\u0645\u062a\u064a",
                        BigDecimal.ZERO,
                        1,
                        true));
        ItemSpecificationOption redRice = specificationOptionRepository.save(
                new ItemSpecificationOption(
                        riceType.getId(),
                        "Red rice",
                        "\u0623\u0631\u0632 \u0623\u062d\u0645\u0631",
                        new BigDecimal("5.0000"),
                        2,
                        false));
        entityManager.flush();
        entityManager.clear();

        assertThat(specificationRepository.searchAccessible(
                        kabsa.getId(), SpecificationType.RICE_TYPE, null))
                .extracting(ItemSpecification::getId)
                .containsExactly(riceType.getId());
        assertThat(specificationOptionRepository.searchAccessible(riceType.getId(), null))
                .extracting(ItemSpecificationOption::getId)
                .containsExactly(basmati.getId(), redRice.getId());
        assertThat(specificationOptionRepository.searchAccessible(
                        riceType.getId(), "\u0623\u062d\u0645\u0631"))
                .extracting(ItemSpecificationOption::getId)
                .containsExactly(redRice.getId());
        assertThat(specificationOptionRepository.findAccessibleDefault(riceType.getId()))
                .get()
                .extracting(ItemSpecificationOption::getId)
                .isEqualTo(basmati.getId());
    }

    @Test
    void supportsShababAddOnsAsOptionalBilingualModifiers() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "SHABAB-ADD-ONS");
        entityManager.getEntityManager()
                .createNativeQuery("""
                        UPDATE brands
                        SET name_en = 'SHabab', name_ar = '\u0634\u0628\u0627\u0628'
                        WHERE id = :brandId
                        """)
                .setParameter("brandId", brandId)
                .executeUpdate();
        Menu menu = repository.save(new Menu(
                brandId, "Traditional meals", "\u0627\u0644\u0648\u062c\u0628\u0627\u062a \u0627\u0644\u062a\u0642\u0644\u064a\u062f\u064a\u0629"));
        MenuCategory category = categoryRepository.save(new MenuCategory(
                menu.getId(), null, "Kabsa", "\u0627\u0644\u0643\u0628\u0633\u0629", 1));
        MenuItem kabsa = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Chicken Kabsa",
                "\u0643\u0628\u0633\u0629 \u062f\u062c\u0627\u062c",
                "Traditional rice meal",
                "\u0648\u062c\u0628\u0629 \u0623\u0631\u0632 \u062a\u0642\u0644\u064a\u062f\u064a\u0629",
                null,
                30,
                null));
        ModifierGroup addOns = modifierGroupRepository.save(new ModifierGroup(
                brandId,
                "Add-ons",
                "\u0625\u0636\u0627\u0641\u0627\u062a",
                false,
                0,
                3));
        itemModifierGroupRepository.save(new MenuItemModifierGroup(
                kabsa.getId(), addOns.getId(), 1));
        Modifier extraSalad = modifierRepository.save(new Modifier(
                addOns.getId(),
                "Extra salad",
                "\u0633\u0644\u0637\u0629 \u0625\u0636\u0627\u0641\u064a\u0629",
                new BigDecimal("5.0000")));
        Modifier extraMeat = modifierRepository.save(new Modifier(
                addOns.getId(),
                "Extra meat",
                "\u0644\u062d\u0645 \u0625\u0636\u0627\u0641\u064a",
                new BigDecimal("20.0000")));
        entityManager.flush();
        entityManager.clear();

        assertThat(modifierGroupRepository.searchAccessible(
                        brandId, ModifierGroupStatus.ACTIVE, "\u0625\u0636\u0627\u0641\u0627\u062a"))
                .singleElement()
                .satisfies(group -> {
                    assertThat(group.getId()).isEqualTo(addOns.getId());
                    assertThat(group.isRequired()).isFalse();
                    assertThat(group.getMinSelections()).isZero();
                    assertThat(group.getMaxSelections()).isEqualTo(3);
                });
        assertThat(itemModifierGroupRepository.findAccessibleByMenuItemId(kabsa.getId()))
                .extracting(MenuItemModifierGroup::getModifierGroupId)
                .containsExactly(addOns.getId());
        assertThat(modifierRepository.searchAccessible(
                        addOns.getId(), ModifierStatus.ACTIVE, null))
                .extracting(Modifier::getId)
                .containsExactlyInAnyOrder(extraSalad.getId(), extraMeat.getId());
        assertThat(modifierRepository.searchAccessible(
                        addOns.getId(), ModifierStatus.ACTIVE, "\u0644\u062d\u0645"))
                .singleElement()
                .satisfies(modifier -> {
                    assertThat(modifier.getId()).isEqualTo(extraMeat.getId());
                    assertThat(modifier.getPriceDelta()).isEqualByComparingTo("20.0000");
                });
    }

    @Test
    void supportsCheesyPalBrandSpecificMenuItemImages() {
        UUID companyId = insertCompany();
        UUID cheesyPalBrandId = insertBrand(companyId, "CHEESYPAL-IMAGES");
        entityManager.getEntityManager()
                .createNativeQuery("""
                        UPDATE brands
                        SET name_en = 'CheesyPal', name_ar = '\u062a\u0634\u064a\u0632\u064a \u0628\u0627\u0644'
                        WHERE id = :brandId
                        """)
                .setParameter("brandId", cheesyPalBrandId)
                .executeUpdate();
        Menu menu = repository.save(new Menu(
                cheesyPalBrandId,
                "Burgers",
                "\u0627\u0644\u0628\u0631\u063a\u0631"));
        MenuCategory category = categoryRepository.save(new MenuCategory(
                menu.getId(),
                null,
                "Cheese burgers",
                "\u0628\u0631\u063a\u0631 \u0627\u0644\u062c\u0628\u0646",
                1));
        MenuItem burger = itemRepository.save(new MenuItem(
                companyId,
                cheesyPalBrandId,
                menu.getId(),
                category.getId(),
                null,
                "Classic Cheeseburger",
                "\u062a\u0634\u064a\u0632 \u0628\u0631\u063a\u0631 \u0643\u0644\u0627\u0633\u064a\u0643",
                "Beef burger with melted cheese",
                "\u0628\u0631\u063a\u0631 \u0644\u062d\u0645 \u0645\u0639 \u062c\u0628\u0646 \u0630\u0627\u0626\u0628",
                "menu/cheesypal/classic-cheeseburger.webp",
                12,
                null));
        entityManager.flush();
        entityManager.clear();

        assertThat(itemRepository.findAccessibleById(burger.getId()))
                .get()
                .satisfies(saved -> {
                    assertThat(saved.getBrandId()).isEqualTo(cheesyPalBrandId);
                    assertThat(saved.getImageFileId())
                            .isEqualTo("menu/cheesypal/classic-cheeseburger.webp");
                });

        MenuItem saved = itemRepository.findAccessibleById(burger.getId()).orElseThrow();
        saved.updateDisplay(
                saved.getDisplayNameEn(),
                saved.getDisplayNameAr(),
                saved.getDescriptionEn(),
                saved.getDescriptionAr(),
                "menu/cheesypal/classic-cheeseburger-v2.webp");
        entityManager.flush();
        entityManager.clear();

        assertThat(itemRepository.findAccessibleById(burger.getId()))
                .get()
                .extracting(MenuItem::getImageFileId)
                .isEqualTo("menu/cheesypal/classic-cheeseburger-v2.webp");
    }

    @Test
    void supportsCheesyPalRequiredBilingualModifiers() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "CHEESYPAL-MODIFIERS");
        entityManager.getEntityManager()
                .createNativeQuery("""
                        UPDATE brands
                        SET name_en = 'CheesyPal', name_ar = '\u062a\u0634\u064a\u0632\u064a \u0628\u0627\u0644'
                        WHERE id = :brandId
                        """)
                .setParameter("brandId", brandId)
                .executeUpdate();
        Menu menu = repository.save(new Menu(
                brandId, "Burgers", "\u0627\u0644\u0628\u0631\u063a\u0631"));
        MenuCategory category = categoryRepository.save(new MenuCategory(
                menu.getId(), null, "Cheese burgers", "\u0628\u0631\u063a\u0631 \u0627\u0644\u062c\u0628\u0646", 1));
        MenuItem burger = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Classic Cheeseburger",
                "\u062a\u0634\u064a\u0632 \u0628\u0631\u063a\u0631 \u0643\u0644\u0627\u0633\u064a\u0643",
                "Beef burger with melted cheese",
                "\u0628\u0631\u063a\u0631 \u0644\u062d\u0645 \u0645\u0639 \u062c\u0628\u0646 \u0630\u0627\u0626\u0628",
                null,
                12,
                null));
        ModifierGroup cheeseChoice = modifierGroupRepository.save(new ModifierGroup(
                brandId,
                "Choose your cheese",
                "\u0627\u062e\u062a\u0631 \u0646\u0648\u0639 \u0627\u0644\u062c\u0628\u0646",
                true,
                1,
                1));
        itemModifierGroupRepository.save(new MenuItemModifierGroup(
                burger.getId(), cheeseChoice.getId(), 1));
        Modifier cheddar = modifierRepository.save(new Modifier(
                cheeseChoice.getId(),
                "Cheddar",
                "\u0634\u064a\u062f\u0631",
                BigDecimal.ZERO));
        Modifier swiss = modifierRepository.save(new Modifier(
                cheeseChoice.getId(),
                "Swiss cheese",
                "\u062c\u0628\u0646 \u0633\u0648\u064a\u0633\u0631\u064a",
                new BigDecimal("3.0000")));
        entityManager.flush();
        entityManager.clear();

        assertThat(modifierGroupRepository.searchAccessible(
                        brandId, ModifierGroupStatus.ACTIVE, "\u0646\u0648\u0639 \u0627\u0644\u062c\u0628\u0646"))
                .singleElement()
                .satisfies(group -> {
                    assertThat(group.getId()).isEqualTo(cheeseChoice.getId());
                    assertThat(group.isRequired()).isTrue();
                    assertThat(group.getMinSelections()).isOne();
                    assertThat(group.getMaxSelections()).isOne();
                });
        assertThat(itemModifierGroupRepository.findAccessibleByMenuItemIdAndModifierGroupId(
                        burger.getId(), cheeseChoice.getId()))
                .isPresent();
        assertThat(modifierRepository.searchAccessible(
                        cheeseChoice.getId(), ModifierStatus.ACTIVE, null))
                .extracting(Modifier::getId)
                .containsExactlyInAnyOrder(cheddar.getId(), swiss.getId());
        assertThat(modifierRepository.searchAccessible(
                        cheeseChoice.getId(), ModifierStatus.ACTIVE, "\u0633\u0648\u064a\u0633\u0631\u064a"))
                .singleElement()
                .satisfies(modifier -> {
                    assertThat(modifier.getId()).isEqualTo(swiss.getId());
                    assertThat(modifier.getPriceDelta()).isEqualByComparingTo("3.0000");
                });
    }

    @Test
    void persistsAndFindsUnavailableMenuItemAtOutlet() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "AVAILABILITY");
        UUID outletId = insertOutlet(companyId, brandId);
        Menu menu = repository.save(new Menu(brandId, "Main", "Main Arabic"));
        MenuCategory category = categoryRepository.save(
                new MenuCategory(menu.getId(), null, "Mains", "Mains Arabic", 1));
        MenuItem item = itemRepository.save(new MenuItem(
                companyId,
                brandId,
                menu.getId(),
                category.getId(),
                null,
                "Burger",
                "Burger Arabic",
                "Beef burger",
                "Beef burger Arabic",
                null,
                10,
                null));
        BranchAvailability availability = availabilityRepository.save(new BranchAvailability(
                item.getId(),
                outletId,
                null,
                false,
                "Sold out",
                "\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646"));
        entityManager.flush();
        entityManager.clear();

        assertThat(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(
                        item.getId(), outletId))
                .get()
                .extracting(BranchAvailability::getId)
                .isEqualTo(availability.getId());
        assertThat(availabilityRepository.findAccessibleByOutletId(outletId, false))
                .extracting(BranchAvailability::getId)
                .containsExactly(availability.getId());
    }

    private UUID insertCompany() {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO ikal_companies (
                            name_en, name_ar, code, country_code, timezone, default_currency, status
                        ) VALUES (
                            'Menu Test Co', 'شركة اختبار القوائم', :code,
                            'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("code", "MENU-CO-" + System.nanoTime())
                .getSingleResult();
    }

    private UUID insertBrand(UUID companyId, String prefix) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO brands (
                            ikal_company_id, name_en, name_ar, brand_code, brand_type, status
                        ) VALUES (
                            :companyId, 'Menu Brand', 'علامة القائمة', :code, 'RESTAURANT', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .setParameter("code", prefix + "-" + System.nanoTime())
                .getSingleResult();
    }

    private UUID insertOutlet(UUID companyId, UUID brandId) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO outlets (
                            ikal_company_id, legal_entity_id, brand_id, name_en, name_ar,
                            outlet_type, status
                        ) VALUES (
                            :companyId, NULL, :brandId, 'Menu Outlet', 'Menu Outlet Arabic',
                            'PHYSICAL_BRANCH', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .setParameter("brandId", brandId)
                .getSingleResult();
    }

    private UUID insertProduct(UUID companyId) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO products (
                            ikal_company_id, product_category_id, name_en, name_ar,
                            product_type, base_unit, status
                        ) VALUES (
                            :companyId, NULL, 'Shared Chicken', 'Shared Chicken Arabic',
                            'SEMI_FINISHED', 'KG', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .getSingleResult();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
