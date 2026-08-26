package com.ikal.ops.menu.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.dto.CreateMenuItemCommand;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.MenuItemSearchQuery;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemCommand;
import com.ikal.ops.menu.mapper.MenuItemMapper;
import com.ikal.ops.menu.repository.MenuCategoryRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.product.domain.Product;
import com.ikal.ops.product.repository.ProductRepository;
import com.ikal.ops.product.repository.ProductVariantRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import jakarta.persistence.OptimisticLockException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DefaultMenuItemManagementService implements MenuItemManagementService {
    private static final String MENU_READ = "menu.read";
    private static final String MENU_MANAGE = "menu.manage";

    private final MenuItemRepository items;
    private final MenuRepository menus;
    private final MenuCategoryRepository categories;
    private final BrandRepository brands;
    private final ProductRepository products;
    private final ProductVariantRepository productVariants;
    private final FileAssetRepository fileAssets;
    private final AuditService audit;
    private final MenuItemMapper mapper;
    private final MenuPublicQueryService publicQueries;
    private final KitchenRepository kitchens;
    private final OutletRepository outlets;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultMenuItemManagementService(
            MenuItemRepository items, MenuRepository menus, MenuCategoryRepository categories,
            BrandRepository brands, ProductRepository products,
            ProductVariantRepository productVariants, FileAssetRepository fileAssets,
            AuditService audit, MenuItemMapper mapper, MenuPublicQueryService publicQueries,
            KitchenRepository kitchens, OutletRepository outlets) {
        this.items = Objects.requireNonNull(items);
        this.menus = Objects.requireNonNull(menus);
        this.categories = Objects.requireNonNull(categories);
        this.brands = Objects.requireNonNull(brands);
        this.products = Objects.requireNonNull(products);
        this.productVariants = Objects.requireNonNull(productVariants);
        this.fileAssets = Objects.requireNonNull(fileAssets);
        this.audit = Objects.requireNonNull(audit);
        this.mapper = Objects.requireNonNull(mapper);
        this.publicQueries = Objects.requireNonNull(publicQueries);
        this.kitchens = Objects.requireNonNull(kitchens);
        this.outlets = Objects.requireNonNull(outlets);
    }

    DefaultMenuItemManagementService(
            MenuItemRepository items, MenuRepository menus, MenuCategoryRepository categories,
            BrandRepository brands, ProductRepository products,
            ProductVariantRepository productVariants, FileAssetRepository fileAssets,
            AuditService audit, MenuItemMapper mapper, MenuPublicQueryService publicQueries) {
        this.items = Objects.requireNonNull(items);
        this.menus = Objects.requireNonNull(menus);
        this.categories = Objects.requireNonNull(categories);
        this.brands = Objects.requireNonNull(brands);
        this.products = Objects.requireNonNull(products);
        this.productVariants = Objects.requireNonNull(productVariants);
        this.fileAssets = Objects.requireNonNull(fileAssets);
        this.audit = Objects.requireNonNull(audit);
        this.mapper = Objects.requireNonNull(mapper);
        this.publicQueries = Objects.requireNonNull(publicQueries);
        this.kitchens = null;
        this.outlets = null;
    }

    @Override
    @Transactional
    public MenuItemResponse createItem(CreateMenuItemCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser requiredUser = requireUser(user);
        Brand brand = loadBrand(command.brandId());
        requireCompany(brand, requiredUser);
        requireScopedPermission(requiredUser, MENU_MANAGE, brand);
        Menu menu = menus.findAccessibleById(command.menuId())
                .filter(candidate -> candidate.getBrandId().equals(brand.getId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu"));
        MenuCategory category = categories.findAccessibleById(command.menuCategoryId())
                .filter(candidate -> candidate.getMenuId().equals(menu.getId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu category"));
        validateProductLink(command.productId(), command.productVariantId(), brand.getIkalCompanyId());
        validateImage(command.imageFileId(), brand);
        String kitchenRoutingKey = routingKeyForBrandKitchen(command.kitchenId(), brand);
        MenuItem item = new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), category.getId(),
                command.productId(), command.productVariantId(),
                command.displayNameEn(), command.displayNameAr(),
                command.descriptionEn(), command.descriptionAr(), command.imageFileId(),
                command.estimatedPrepMinutes(), command.preparationStation(), kitchenRoutingKey);
        item.updateNutrition(command.caloriesKcal());
        MenuItem saved = items.save(item);
        audit.record(AuditCommand.of(
                brand.getIkalCompanyId(), brand.getLegalEntityId(), brand.getId(),
                requiredUser.userId(), "menu.item.created", "MENU_ITEM", saved.getId()));
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public MenuItemResponse getItem(UUID id, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(id);
        requireItemAccess(item, requiredUser, MENU_READ);
        return mapper.toResponse(item);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicMenuItemDetailResponse previewItem(UUID id, String locale, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(id);
        requireItemAccess(item, requiredUser, MENU_MANAGE);
        validateItemImage(item);
        return publicQueries.previewMenuItem(item.getId(), locale);
    }

    @Override
    @Transactional
    public MenuItemResponse updateItem(
            UUID id, UpdateMenuItemCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(id);
        requireItemAccess(item, requiredUser, MENU_MANAGE);
        requireVersion(item, command.version());
        MenuItemAuditSnapshot before = MenuItemAuditSnapshot.capture(item);
        MenuCategory category = categories.findAccessibleById(command.menuCategoryId())
                .filter(candidate -> candidate.getMenuId().equals(item.getMenuId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu category"));
        if (command.clearProduct()
                && (command.productId() != null || command.productVariantId() != null)) {
            throw new IllegalArgumentException(
                    "productId/productVariantId and clearProduct cannot both be supplied");
        }
        validateProductLink(command.productId(), command.productVariantId(), item.getIkalCompanyId());
        validateImage(command.imageFileId(), item.getIkalCompanyId(), item.getBrandId());
        String kitchenRoutingKey = command.kitchenId() == null
                ? item.getKitchenRoutingKey()
                : routingKeyForBrandKitchen(command.kitchenId(), loadBrand(item.getBrandId()));

        item.moveToCategory(category.getId());
        if (command.clearProduct()) {
            item.clearProduct();
        } else if (command.productId() != null) {
            if (command.productVariantId() == null) {
                item.assignProduct(command.productId());
            } else {
                item.assignProductVariant(command.productId(), command.productVariantId());
            }
        }
        item.updateDisplay(
                command.displayNameEn(), command.displayNameAr(),
                command.descriptionEn(), command.descriptionAr(), command.imageFileId());
        item.updatePreparation(command.estimatedPrepMinutes(), command.preparationStation());
        if (command.clearCalories()) {
            item.updateNutrition(null);
        } else if (command.caloriesKcal() != null) {
            item.updateNutrition(command.caloriesKcal());
        }
        item.changeKitchenRoutingKey(kitchenRoutingKey);
        MenuItem saved = items.save(item);
        Set<String> changedFields = before.changedFields(saved);
        if (!changedFields.isEmpty()) {
            audit.recordMenuItemUpdated(
                    saved.getIkalCompanyId(), saved.getBrandId(), saved.getId(),
                    requiredUser.userId(), changedFields);
        }
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public MenuItemResponse activateItem(UUID id, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(id);
        requireItemAccess(item, requiredUser, MENU_MANAGE);
        validateItemImage(item);
        if (item.getStatus() == com.ikal.ops.menu.domain.MenuItemStatus.ACTIVE) {
            return mapper.toResponse(item);
        }
        item.activate();
        MenuItem saved = items.save(item);
        audit.record(AuditCommand.of(
                saved.getIkalCompanyId(), null, saved.getBrandId(), requiredUser.userId(),
                "menu.item.activated", "MENU_ITEM", saved.getId()));
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuItemResponse> searchItems(MenuItemSearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        CurrentUser requiredUser = requireUser(user);
        Brand brand = loadBrand(query.brandId());
        requireCompany(brand, requiredUser);
        requireScopedPermission(requiredUser, MENU_READ, brand);
        Menu menu = menus.findAccessibleById(query.menuId())
                .filter(candidate -> candidate.getBrandId().equals(brand.getId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu"));
        return mapper.toResponses(items.searchAccessible(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), query.menuCategoryId(),
                query.status(), optionalText(query.query())));
    }

    private void validateProductLink(UUID productId, UUID productVariantId, UUID companyId) {
        if (productVariantId != null && productId == null) {
            throw new IllegalArgumentException("productVariantId requires productId");
        }
        if (productId == null) {
            return;
        }
        Product product = products.findAccessibleById(productId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("product"));
        if (!product.belongsToIkalCompany(companyId)) {
            throw NotFoundOrAccessDeniedException.forResource("product");
        }
        if (productVariantId != null) {
            productVariants.findAccessibleById(productVariantId)
                    .filter(variant -> productId.equals(variant.getProductId()))
                    .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("product variant"));
        }
    }

    private String routingKeyForBrandKitchen(UUID kitchenId, Brand brand) {
        if (kitchenId == null || kitchens == null || outlets == null) return "GENERAL";
        Kitchen kitchen = kitchens.findAccessibleById(kitchenId)
                .filter(candidate -> candidate.belongsToIkalCompany(brand.getIkalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("kitchen"));
        Outlet outlet = outlets.findAccessibleById(kitchen.getOutletId())
                .filter(candidate -> candidate.getBrandId().equals(brand.getId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("kitchen"));
        return kitchen.getRoutingKey();
    }

    private void validateImage(String imageFileId, Brand brand) {
        validateImage(imageFileId, brand.getIkalCompanyId(), brand.getId());
    }

    private void validateItemImage(MenuItem item) {
        if (!StringUtils.hasText(item.getImageFileId())) {
            return;
        }
        validateImage(item.getImageFileId(), item.getIkalCompanyId(), item.getBrandId());
    }

    private void validateImage(String imageFileId, UUID companyId, UUID brandId) {
        if (!StringUtils.hasText(imageFileId) || imageFileId.startsWith("/catalog/")) {
            return;
        }
        final UUID fileId;
        try {
            fileId = UUID.fromString(imageFileId.trim());
        } catch (IllegalArgumentException exception) {
            throw NotFoundOrAccessDeniedException.forResource("menu image");
        }
        FileAsset file = fileAssets.findAccessibleByIdAndIkalCompanyId(
                        fileId, companyId)
                .filter(asset -> asset.getPurpose() == FilePurpose.MENU_IMAGE)
                .filter(asset -> asset.getBrandId() == null || brandId.equals(asset.getBrandId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu image"));
        if (file.isVirusScanPending()) {
            throw UploadException.scanPending();
        }
        if (!file.hasPassedVirusScan()) {
            throw UploadException.scanFailed();
        }
    }

    private MenuItem loadItem(UUID id) {
        Objects.requireNonNull(id, "id is required");
        return items.findAccessibleById(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu item"));
    }

    private Brand loadBrand(UUID id) {
        Objects.requireNonNull(id, "brandId is required");
        return brands.findAccessibleById(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
    }

    private void requireItemAccess(MenuItem item, CurrentUser user, String permission) {
        if (!item.getIkalCompanyId().equals(user.ikalCompanyId()) && !user.isCeo()) {
            throw NotFoundOrAccessDeniedException.forResource("menu item");
        }
        if (!user.hasPermission(permission)
                || !(user.isCeo()
                || hasExplicitScope(user, com.ikal.ops.security.ScopeType.IKAL_COMPANY,
                        item.getIkalCompanyId())
                || user.hasScope(com.ikal.ops.security.ScopeType.BRAND, item.getBrandId()))) {
            throw NotFoundOrAccessDeniedException.forResource("menu item");
        }
    }

    private static void requireCompany(Brand brand, CurrentUser user) {
        if (!brand.belongsToIkalCompany(user.ikalCompanyId()) && !user.isCeo()) {
            throw NotFoundOrAccessDeniedException.forResource("brand");
        }
    }

    private static void requireVersion(MenuItem item, Long expected) {
        if (expected == null || !Objects.equals(item.getVersion(), expected)) {
            throw new OptimisticLockException("Menu item version is stale");
        }
    }

    private static void requireScopedPermission(CurrentUser user, String permission, Brand brand) {
        if (!user.hasPermission(permission)
                || !(user.isCeo()
                || hasExplicitScope(user, com.ikal.ops.security.ScopeType.IKAL_COMPANY,
                        brand.getIkalCompanyId())
                || user.hasScope(com.ikal.ops.security.ScopeType.BRAND, brand.getId()))) {
            throw NotFoundOrAccessDeniedException.forResource("menu item");
        }
    }

    private static boolean hasExplicitScope(
            CurrentUser user, com.ikal.ops.security.ScopeType type, UUID resourceId) {
        return user.scopes().stream().anyMatch(scope -> scope.matches(type, resourceId));
    }

    private static CurrentUser requireUser(CurrentUser user) {
        return Objects.requireNonNull(user, "user is required");
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private record MenuItemAuditSnapshot(
            UUID menuCategoryId, UUID productId, UUID productVariantId,
            String displayNameEn, String displayNameAr,
            String descriptionEn, String descriptionAr, String imageFileId,
            Integer caloriesKcal, Integer estimatedPrepMinutes,
            Object preparationStation, String kitchenRoutingKey) {

        private static MenuItemAuditSnapshot capture(MenuItem item) {
            return new MenuItemAuditSnapshot(
                    item.getMenuCategoryId(), item.getProductId(), item.getProductVariantId(),
                    item.getDisplayNameEn(),
                    item.getDisplayNameAr(), item.getDescriptionEn(), item.getDescriptionAr(),
                    item.getImageFileId(), item.getCaloriesKcal(), item.getEstimatedPrepMinutes(),
                    item.getPreparationStation(), item.getKitchenRoutingKey());
        }

        private Set<String> changedFields(MenuItem item) {
            Set<String> fields = new TreeSet<>();
            addIfChanged(fields, "menuCategoryId", menuCategoryId, item.getMenuCategoryId());
            addIfChanged(fields, "productId", productId, item.getProductId());
            addIfChanged(fields, "productVariantId", productVariantId, item.getProductVariantId());
            addIfChanged(fields, "displayNameEn", displayNameEn, item.getDisplayNameEn());
            addIfChanged(fields, "displayNameAr", displayNameAr, item.getDisplayNameAr());
            addIfChanged(fields, "descriptionEn", descriptionEn, item.getDescriptionEn());
            addIfChanged(fields, "descriptionAr", descriptionAr, item.getDescriptionAr());
            addIfChanged(fields, "imageFileId", imageFileId, item.getImageFileId());
            addIfChanged(fields, "caloriesKcal", caloriesKcal, item.getCaloriesKcal());
            addIfChanged(fields, "estimatedPrepMinutes", estimatedPrepMinutes,
                    item.getEstimatedPrepMinutes());
            addIfChanged(fields, "preparationStation", preparationStation,
                    item.getPreparationStation());
            addIfChanged(fields, "kitchenRoutingKey", kitchenRoutingKey,
                    item.getKitchenRoutingKey());
            return fields;
        }

        private static void addIfChanged(
                Set<String> fields, String field, Object before, Object after) {
            if (!Objects.equals(before, after)) {
                fields.add(field);
            }
        }
    }
}
