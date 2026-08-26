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
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.KitchenStationType;
import com.ikal.ops.menu.dto.CreateMenuItemCommand;
import com.ikal.ops.menu.dto.UpdateMenuItemCommand;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.mapper.MenuItemMapper;
import com.ikal.ops.menu.repository.MenuCategoryRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.product.repository.ProductRepository;
import com.ikal.ops.product.repository.ProductVariantRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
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
class DefaultMenuItemManagementServiceTest {
    @Mock private MenuItemRepository items;
    @Mock private MenuRepository menus;
    @Mock private MenuCategoryRepository categories;
    @Mock private BrandRepository brands;
    @Mock private ProductRepository products;
    @Mock private ProductVariantRepository productVariants;
    @Mock private FileAssetRepository fileAssets;
    @Mock private AuditService audit;
    @Mock private MenuItemMapper mapper;
    @Mock private MenuPublicQueryService publicQueries;
    private DefaultMenuItemManagementService service;
    private UUID companyId;
    private UUID brandId;
    private CurrentUser user;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        user = new CurrentUser(
                UUID.randomUUID(), companyId, "menu-admin",
                Set.of("menu.manage"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        service = new DefaultMenuItemManagementService(
                items, menus, categories, brands, products,
                productVariants, fileAssets, audit, mapper,
                publicQueries);
    }

    @Test
    void createsItemWithinValidatedHierarchyAndRecordsCompleteAuditEvent() throws Exception {
        UUID legalEntityId = UUID.randomUUID();
        Brand brand = new Brand(companyId, "Luqma", "\u0644\u0642\u0645\u0629", "LUQMA", BrandType.CLOUD);
        brand.assignLegalEntity(legalEntityId);
        Menu menu = new Menu(brandId, "Premium", "\u0641\u0627\u062e\u0631");
        setId(brand, brandId);
        setId(menu, UUID.randomUUID());
        MenuCategory category = new MenuCategory(
                menu.getId(), null, "Pastries", "\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a", 1);
        setId(category, UUID.randomUUID());
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(menus.findAccessibleById(menu.getId())).thenReturn(Optional.of(menu));
        when(categories.findAccessibleById(category.getId())).thenReturn(Optional.of(category));
        when(items.save(any(MenuItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.createItem(new CreateMenuItemCommand(
                brandId, menu.getId(), category.getId(), null, null,
                "Premium Pastry", "\u0645\u0639\u062c\u0646\u0627\u062a \u0641\u0627\u062e\u0631\u0629",
                "Premium presentation", "\u062a\u0642\u062f\u064a\u0645 \u0641\u0627\u062e\u0631",
                null, 15, null, null, 420), user);

        ArgumentCaptor<MenuItem> captor = ArgumentCaptor.forClass(MenuItem.class);
        verify(items).save(captor.capture());
        assertThat(captor.getValue().getBrandId()).isEqualTo(brandId);
        assertThat(captor.getValue().getMenuId()).isEqualTo(menu.getId());
        assertThat(captor.getValue().getMenuCategoryId()).isEqualTo(category.getId());
        assertThat(captor.getValue().getKitchenRoutingKey()).isEqualTo("GENERAL");
        assertThat(captor.getValue().getCaloriesKcal()).isEqualTo(420);
        ArgumentCaptor<AuditCommand> auditCaptor = ArgumentCaptor.forClass(AuditCommand.class);
        verify(audit).record(auditCaptor.capture());
        AuditCommand auditCommand = auditCaptor.getValue();
        assertThat(auditCommand.ikalCompanyId()).isEqualTo(companyId);
        assertThat(auditCommand.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(auditCommand.brandId()).isEqualTo(brandId);
        assertThat(auditCommand.actorUserId()).isEqualTo(user.userId());
        assertThat(auditCommand.action()).isEqualTo("menu.item.created");
        assertThat(auditCommand.resourceType()).isEqualTo("MENU_ITEM");
        assertThat(auditCommand.resourceId()).isEqualTo(captor.getValue().getId());
        assertThat(auditCommand.detailsJson()).isNull();

        InOrder persistenceThenAudit = inOrder(items, audit);
        persistenceThenAudit.verify(items).save(any(MenuItem.class));
        persistenceThenAudit.verify(audit).record(any(AuditCommand.class));
    }

    @Test
    void doesNotAuditMenuItemCreationWhenPersistenceFails() throws Exception {
        Brand brand = new Brand(companyId, "Luqma", "\u0644\u0642\u0645\u0629", "LUQMA", BrandType.CLOUD);
        Menu menu = new Menu(brandId, "Premium", "\u0641\u0627\u062e\u0631");
        setId(brand, brandId);
        setId(menu, UUID.randomUUID());
        MenuCategory category = new MenuCategory(
                menu.getId(), null, "Pastries", "\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a", 1);
        setId(category, UUID.randomUUID());
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(menus.findAccessibleById(menu.getId())).thenReturn(Optional.of(menu));
        when(categories.findAccessibleById(category.getId())).thenReturn(Optional.of(category));
        when(items.save(any(MenuItem.class))).thenThrow(new IllegalStateException("database unavailable"));

        assertThatThrownBy(() -> service.createItem(
                        new CreateMenuItemCommand(
                                brandId, menu.getId(), category.getId(), null,
                                "Premium Pastry", "\u0645\u0639\u062c\u0646\u0627\u062a \u0641\u0627\u062e\u0631\u0629",
                                "Premium pastry", "\u0648\u0635\u0641 \u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a", null, 15, null),
                        user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("database unavailable");

        verify(audit, never()).record(any(AuditCommand.class));
    }

    @Test
    void rejectsMenuItemCreationWhenMenuBelongsToAnotherBrand() throws Exception {
        Brand brand = new Brand(companyId, "Luqma", "\u0644\u0642\u0645\u0629", "LUQMA", BrandType.CLOUD);
        setId(brand, brandId);
        Menu foreignMenu = new Menu(
                UUID.randomUUID(), "Foreign menu", "\u0642\u0627\u0626\u0645\u0629 \u0623\u062e\u0631\u0649");
        setId(foreignMenu, UUID.randomUUID());
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(menus.findAccessibleById(foreignMenu.getId())).thenReturn(Optional.of(foreignMenu));

        assertThatThrownBy(() -> service.createItem(
                        new CreateMenuItemCommand(
                                brandId, foreignMenu.getId(), UUID.randomUUID(), null,
                                "Item", "\u0639\u0646\u0635\u0631", "Description", "\u0648\u0635\u0641",
                                null, 5, null),
                        user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(categories, never()).findAccessibleById(any());
        verify(items, never()).save(any());
        verify(audit, never()).record(any(AuditCommand.class));
    }

    @Test
    void rejectsMenuItemCreationWhenCategoryBelongsToAnotherMenu() throws Exception {
        Brand brand = new Brand(companyId, "Luqma", "\u0644\u0642\u0645\u0629", "LUQMA", BrandType.CLOUD);
        setId(brand, brandId);
        Menu menu = new Menu(brandId, "Main", "\u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629");
        setId(menu, UUID.randomUUID());
        MenuCategory foreignCategory = new MenuCategory(
                UUID.randomUUID(), null, "Foreign", "\u0623\u062e\u0631\u0649", 1);
        setId(foreignCategory, UUID.randomUUID());
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(menus.findAccessibleById(menu.getId())).thenReturn(Optional.of(menu));
        when(categories.findAccessibleById(foreignCategory.getId()))
                .thenReturn(Optional.of(foreignCategory));

        assertThatThrownBy(() -> service.createItem(
                        new CreateMenuItemCommand(
                                brandId, menu.getId(), foreignCategory.getId(), null,
                                "Item", "\u0639\u0646\u0635\u0631", "Description", "\u0648\u0635\u0641",
                                null, 5, null),
                        user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(items, never()).save(any());
        verify(audit, never()).record(any(AuditCommand.class));
    }

    @Test
    void updatesPresentationCategoryProductAndPreparationWithAudit() throws Exception {
        UUID menuId = UUID.randomUUID();
        UUID oldCategoryId = UUID.randomUUID();
        MenuItem item = new MenuItem(
                companyId, brandId, menuId, oldCategoryId, UUID.randomUUID(),
                "Old", "\u0642\u062f\u064a\u0645", "Old description", "\u0648\u0635\u0641 \u0642\u062f\u064a\u0645",
                null, 10, null, "LEGACY_KITCHEN");
        setId(item, UUID.randomUUID());
        setVersion(item, 3L);
        MenuCategory newCategory = new MenuCategory(
                menuId, null, "Premium", "\u0641\u0627\u062e\u0631", 1);
        setId(newCategory, UUID.randomUUID());
        when(items.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(categories.findAccessibleById(newCategory.getId()))
                .thenReturn(Optional.of(newCategory));
        when(items.save(item)).thenReturn(item);

        service.updateItem(item.getId(), new UpdateMenuItemCommand(
                newCategory.getId(), null, null, true,
                "Updated", "\u0645\u062d\u062f\u062b", "Updated description", "\u0648\u0635\u0641 \u0645\u062d\u062f\u062b",
                null, 14, null, null, 3L, 560, false), user);

        assertThat(item.getMenuCategoryId()).isEqualTo(newCategory.getId());
        assertThat(item.getProductId()).isNull();
        assertThat(item.getDisplayNameEn()).isEqualTo("Updated");
        assertThat(item.getImageFileId()).isNull();
        assertThat(item.getEstimatedPrepMinutes()).isEqualTo(14);
        assertThat(item.getCaloriesKcal()).isEqualTo(560);
        assertThat(item.getKitchenRoutingKey()).isEqualTo("LEGACY_KITCHEN");
        verify(items).save(item);
        verify(audit).recordMenuItemUpdated(
                companyId, brandId, item.getId(), user.userId(),
                Set.of(
                        "menuCategoryId", "productId", "displayNameEn", "displayNameAr",
                        "descriptionEn", "descriptionAr",
                        "caloriesKcal", "estimatedPrepMinutes"));
    }

    @Test
    void doesNotAuditMenuItemUpdateWhenPersistenceFails() throws Exception {
        MenuItem item = menuItem();
        setVersion(item, 2L);
        MenuCategory category = new MenuCategory(
                item.getMenuId(), null, "Updated", "\u0645\u062d\u062f\u062b", 1);
        setId(category, UUID.randomUUID());
        when(items.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(categories.findAccessibleById(category.getId())).thenReturn(Optional.of(category));
        when(items.save(item)).thenThrow(new IllegalStateException("database unavailable"));

        assertThatThrownBy(() -> service.updateItem(
                        item.getId(),
                        new UpdateMenuItemCommand(
                                category.getId(), null, null, false, "Updated", "\u0645\u062d\u062f\u062b",
                                "Updated description", "\u0648\u0635\u0641 \u0645\u062d\u062f\u062b",
                                null, 8, null, 2L),
                        user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("database unavailable");

        verify(audit, never()).recordMenuItemUpdated(any(), any(), any(), any(), any());
    }

    @Test
    void activatesInactiveItemWithPermissionPersistenceAndAudit() throws Exception {
        MenuItem item = menuItem();
        item.deactivate("Seasonal pause");
        when(items.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(items.save(item)).thenReturn(item);

        service.activateItem(item.getId(), user);

        assertThat(item.getStatus()).isEqualTo(com.ikal.ops.menu.domain.MenuItemStatus.ACTIVE);
        verify(items).save(item);
        verify(audit).record(any());
    }

    @Test
    void alreadyActiveItemDoesNotPersistOrAudit() throws Exception {
        MenuItem item = menuItem();
        when(items.findAccessibleById(item.getId())).thenReturn(Optional.of(item));

        service.activateItem(item.getId(), user);

        verify(items, never()).save(any());
        verify(audit, never()).record(any());
    }

    @Test
    void protectsPreviewWithManagePermissionAndExactItemBrandScope() throws Exception {
        MenuItem item = menuItem();
        PublicMenuItemDetailResponse projection = org.mockito.Mockito.mock(
                PublicMenuItemDetailResponse.class);
        when(items.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(publicQueries.previewMenuItem(item.getId(), "ar")).thenReturn(projection);

        assertThat(service.previewItem(item.getId(), "ar", user)).isSameAs(projection);

        verify(publicQueries).previewMenuItem(item.getId(), "ar");
    }

    @Test
    void concealsPreviewFromAUserScopedToAnotherBrand() throws Exception {
        MenuItem item = menuItem();
        CurrentUser wrongBrandUser = new CurrentUser(
                UUID.randomUUID(), companyId, "other-brand-admin",
                Set.of("menu.manage"),
                Set.of(new ResolvedScope(ScopeType.BRAND, UUID.randomUUID())));
        when(items.findAccessibleById(item.getId())).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> service.previewItem(item.getId(), "en", wrongBrandUser))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(publicQueries, never()).previewMenuItem(any(), any());
    }

    @Test
    void rejectsPendingAndInfectedImagesButAllowsCleanImagesForPublicationAndPreview()
            throws Exception {
        FileAsset pending = menuImage();
        FileAsset infected = menuImage();
        infected.markInfected();
        FileAsset clean = menuImage();
        clean.markClean();
        MenuItem pendingItem = menuItemWithImage(pending.getId().toString());
        MenuItem infectedItem = menuItemWithImage(infected.getId().toString());
        MenuItem cleanItem = menuItemWithImage(clean.getId().toString());
        cleanItem.deactivate("Awaiting publication review");
        PublicMenuItemDetailResponse projection = org.mockito.Mockito.mock(
                PublicMenuItemDetailResponse.class);
        when(items.findAccessibleById(pendingItem.getId())).thenReturn(Optional.of(pendingItem));
        when(items.findAccessibleById(infectedItem.getId())).thenReturn(Optional.of(infectedItem));
        when(items.findAccessibleById(cleanItem.getId())).thenReturn(Optional.of(cleanItem));
        when(fileAssets.findAccessibleByIdAndIkalCompanyId(pending.getId(), companyId))
                .thenReturn(Optional.of(pending));
        when(fileAssets.findAccessibleByIdAndIkalCompanyId(infected.getId(), companyId))
                .thenReturn(Optional.of(infected));
        when(fileAssets.findAccessibleByIdAndIkalCompanyId(clean.getId(), companyId))
                .thenReturn(Optional.of(clean));
        when(items.save(cleanItem)).thenReturn(cleanItem);
        when(publicQueries.previewMenuItem(cleanItem.getId(), "en")).thenReturn(projection);

        assertThatThrownBy(() -> service.previewItem(pendingItem.getId(), "en", user))
                .isInstanceOf(UploadException.class)
                .hasMessage("upload.file.scan_pending");
        assertThatThrownBy(() -> service.previewItem(infectedItem.getId(), "en", user))
                .isInstanceOf(UploadException.class)
                .hasMessage("upload.file.scan_failed");
        assertThatThrownBy(() -> service.activateItem(pendingItem.getId(), user))
                .isInstanceOf(UploadException.class)
                .hasMessage("upload.file.scan_pending");
        assertThatThrownBy(() -> service.activateItem(infectedItem.getId(), user))
                .isInstanceOf(UploadException.class)
                .hasMessage("upload.file.scan_failed");
        service.activateItem(cleanItem.getId(), user);
        assertThat(cleanItem.getStatus())
                .isEqualTo(com.ikal.ops.menu.domain.MenuItemStatus.ACTIVE);
        assertThat(service.previewItem(cleanItem.getId(), "en", user)).isSameAs(projection);
    }

    @Test
    void preservesArabicEnglishAndSupplementaryUnicodeWithoutNormalizationLoss()
            throws Exception {
        MenuItem item = new MenuItem(
                companyId, brandId, UUID.randomUUID(), UUID.randomUUID(), null,
                "Za’atar Crème 🍽️", "زَعْتَر وكريمة 🍽️",
                "Fresh café plate", "طبق طازج", null, 7, KitchenStationType.PREP);

        assertThat(item.getDisplayNameEn()).isEqualTo("Za’atar Crème 🍽️");
        assertThat(item.getDisplayNameAr()).isEqualTo("زَعْتَر وكريمة 🍽️");
        assertThat(item.getDescriptionEn()).isEqualTo("Fresh café plate");
        assertThat(item.getDescriptionAr()).isEqualTo("طبق طازج");
    }

    private MenuItem menuItem() throws Exception {
        MenuItem item = new MenuItem(
                companyId, brandId, UUID.randomUUID(), UUID.randomUUID(), null,
                "Item", "\u0639\u0646\u0635\u0631", "Description", "\u0648\u0635\u0641", null, 5, null);
        setId(item, UUID.randomUUID());
        return item;
    }

    private MenuItem menuItemWithImage(String imageFileId) throws Exception {
        MenuItem item = new MenuItem(
                companyId, brandId, UUID.randomUUID(), UUID.randomUUID(), null,
                "Item", "عنصر", "Description", "وصف", imageFileId, 5, null);
        setId(item, UUID.randomUUID());
        return item;
    }

    private FileAsset menuImage() throws Exception {
        FileAsset asset = new FileAsset(
                companyId, null, brandId, "menu.png", "menu.png",
                OpaqueStorageKey.generate(), "image/png", 32,
                FilePurpose.MENU_IMAGE, user.userId());
        setId(asset, UUID.randomUUID());
        return asset;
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
