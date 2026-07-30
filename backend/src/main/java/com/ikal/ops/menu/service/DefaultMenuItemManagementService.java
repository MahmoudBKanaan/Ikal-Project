package com.ikal.ops.menu.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.dto.CreateMenuItemCommand;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.MenuItemSearchQuery;
import com.ikal.ops.menu.dto.UpdateMenuItemCommand;
import com.ikal.ops.menu.mapper.MenuItemMapper;
import com.ikal.ops.menu.repository.MenuCategoryRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.product.domain.Product;
import com.ikal.ops.product.repository.ProductRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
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
    private final PermissionService permissions;
    private final AuditService audit;
    private final MenuItemMapper mapper;

    public DefaultMenuItemManagementService(
            MenuItemRepository items, MenuRepository menus, MenuCategoryRepository categories,
            BrandRepository brands, ProductRepository products, PermissionService permissions,
            AuditService audit, MenuItemMapper mapper) {
        this.items = Objects.requireNonNull(items);
        this.menus = Objects.requireNonNull(menus);
        this.categories = Objects.requireNonNull(categories);
        this.brands = Objects.requireNonNull(brands);
        this.products = Objects.requireNonNull(products);
        this.permissions = Objects.requireNonNull(permissions);
        this.audit = Objects.requireNonNull(audit);
        this.mapper = Objects.requireNonNull(mapper);
    }

    @Override
    @Transactional
    public MenuItemResponse createItem(CreateMenuItemCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser requiredUser = requireUser(user);
        Brand brand = loadBrand(command.brandId());
        requireCompany(brand, requiredUser);
        permissions.require(requiredUser, MENU_MANAGE, RequiredScope.brand(brand.getId()));
        Menu menu = menus.findAccessibleById(command.menuId())
                .filter(candidate -> candidate.getBrandId().equals(brand.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Menu not found"));
        MenuCategory category = categories.findAccessibleById(command.menuCategoryId())
                .filter(candidate -> candidate.getMenuId().equals(menu.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Menu category not found"));
        validateProduct(command.productId(), brand.getIkalCompanyId());
        MenuItem saved = items.save(new MenuItem(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), category.getId(),
                command.productId(), command.displayNameEn(), command.displayNameAr(),
                command.descriptionEn(), command.descriptionAr(), command.imageFileId(),
                command.estimatedPrepMinutes(), command.preparationStation()));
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
    @Transactional
    public MenuItemResponse updateItem(
            UUID id, UpdateMenuItemCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(id);
        requireItemAccess(item, requiredUser, MENU_MANAGE);
        MenuItemAuditSnapshot before = MenuItemAuditSnapshot.capture(item);
        MenuCategory category = categories.findAccessibleById(command.menuCategoryId())
                .filter(candidate -> candidate.getMenuId().equals(item.getMenuId()))
                .orElseThrow(() -> new IllegalArgumentException("Menu category not found"));
        if (command.clearProduct() && command.productId() != null) {
            throw new IllegalArgumentException("productId and clearProduct cannot both be supplied");
        }
        validateProduct(command.productId(), item.getIkalCompanyId());

        item.moveToCategory(category.getId());
        if (command.clearProduct()) {
            item.clearProduct();
        } else if (command.productId() != null) {
            item.assignProduct(command.productId());
        }
        item.updateDisplay(
                command.displayNameEn(), command.displayNameAr(),
                command.descriptionEn(), command.descriptionAr(), command.imageFileId());
        item.updatePreparation(command.estimatedPrepMinutes(), command.preparationStation());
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
        permissions.require(requiredUser, MENU_READ, RequiredScope.brand(brand.getId()));
        Menu menu = menus.findAccessibleById(query.menuId())
                .filter(candidate -> candidate.getBrandId().equals(brand.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Menu not found"));
        return mapper.toResponses(items.searchAccessible(
                brand.getIkalCompanyId(), brand.getId(), menu.getId(), query.menuCategoryId(),
                query.status(), optionalText(query.query())));
    }

    private void validateProduct(UUID productId, UUID companyId) {
        if (productId == null) {
            return;
        }
        Product product = products.findAccessibleById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        if (!product.belongsToIkalCompany(companyId)) {
            throw new IllegalArgumentException("Product not found");
        }
    }

    private MenuItem loadItem(UUID id) {
        Objects.requireNonNull(id, "id is required");
        return items.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
    }

    private Brand loadBrand(UUID id) {
        Objects.requireNonNull(id, "brandId is required");
        return brands.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
    }

    private void requireItemAccess(MenuItem item, CurrentUser user, String permission) {
        if (!item.getIkalCompanyId().equals(user.ikalCompanyId()) && !user.isCeo()) {
            throw new IllegalArgumentException("Menu item not found");
        }
        permissions.require(user, permission, RequiredScope.brand(item.getBrandId()));
    }

    private static void requireCompany(Brand brand, CurrentUser user) {
        if (!brand.belongsToIkalCompany(user.ikalCompanyId()) && !user.isCeo()) {
            throw new IllegalArgumentException("Brand not found");
        }
    }

    private static CurrentUser requireUser(CurrentUser user) {
        return Objects.requireNonNull(user, "user is required");
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private record MenuItemAuditSnapshot(
            UUID menuCategoryId, UUID productId, String displayNameEn, String displayNameAr,
            String descriptionEn, String descriptionAr, String imageFileId,
            Integer estimatedPrepMinutes, Object preparationStation) {

        private static MenuItemAuditSnapshot capture(MenuItem item) {
            return new MenuItemAuditSnapshot(
                    item.getMenuCategoryId(), item.getProductId(), item.getDisplayNameEn(),
                    item.getDisplayNameAr(), item.getDescriptionEn(), item.getDescriptionAr(),
                    item.getImageFileId(), item.getEstimatedPrepMinutes(),
                    item.getPreparationStation());
        }

        private Set<String> changedFields(MenuItem item) {
            Set<String> fields = new TreeSet<>();
            addIfChanged(fields, "menuCategoryId", menuCategoryId, item.getMenuCategoryId());
            addIfChanged(fields, "productId", productId, item.getProductId());
            addIfChanged(fields, "displayNameEn", displayNameEn, item.getDisplayNameEn());
            addIfChanged(fields, "displayNameAr", displayNameAr, item.getDisplayNameAr());
            addIfChanged(fields, "descriptionEn", descriptionEn, item.getDescriptionEn());
            addIfChanged(fields, "descriptionAr", descriptionAr, item.getDescriptionAr());
            addIfChanged(fields, "imageFileId", imageFileId, item.getImageFileId());
            addIfChanged(fields, "estimatedPrepMinutes", estimatedPrepMinutes,
                    item.getEstimatedPrepMinutes());
            addIfChanged(fields, "preparationStation", preparationStation,
                    item.getPreparationStation());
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
