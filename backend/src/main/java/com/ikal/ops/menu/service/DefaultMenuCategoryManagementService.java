package com.ikal.ops.menu.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.dto.CreateMenuCategoryRequest;
import com.ikal.ops.menu.dto.MenuCategoryResponse;
import com.ikal.ops.menu.dto.ReorderMenuCategoriesRequest;
import com.ikal.ops.menu.dto.UpdateMenuCategoryRequest;
import com.ikal.ops.menu.mapper.MenuCategoryMapper;
import com.ikal.ops.menu.repository.MenuCategoryRepository;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import jakarta.persistence.OptimisticLockException;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DefaultMenuCategoryManagementService implements MenuCategoryManagementService {
    private final MenuCategoryRepository categories;
    private final MenuRepository menus;
    private final BrandRepository brands;
    private final PermissionService permissions;
    private final AuditService audit;
    private final MenuCategoryMapper mapper;

    public DefaultMenuCategoryManagementService(
            MenuCategoryRepository categories,
            MenuRepository menus,
            BrandRepository brands,
            PermissionService permissions,
            AuditService audit,
            MenuCategoryMapper mapper) {
        this.categories = Objects.requireNonNull(categories);
        this.menus = Objects.requireNonNull(menus);
        this.brands = Objects.requireNonNull(brands);
        this.permissions = Objects.requireNonNull(permissions);
        this.audit = Objects.requireNonNull(audit);
        this.mapper = Objects.requireNonNull(mapper);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuCategoryResponse> search(
            UUID menuId, UUID parentCategoryId, MenuCategoryStatus status, String query, CurrentUser user) {
        Context context = context(menuId, user, "menu.read");
        validateParent(parentCategoryId, menuId);
        return mapper.toResponses(categories.searchAccessible(
                menuId, parentCategoryId, status, StringUtils.hasText(query) ? query.trim() : null));
    }

    @Override
    @Transactional(readOnly = true)
    public MenuCategoryResponse get(UUID categoryId, CurrentUser user) {
        MenuCategory category = category(categoryId);
        context(category.getMenuId(), user, "menu.read");
        return mapper.toResponse(category);
    }

    @Override
    @Transactional
    public MenuCategoryResponse create(CreateMenuCategoryRequest request, CurrentUser user) {
        Objects.requireNonNull(request);
        Context context = context(request.menuId(), user, "menu.manage");
        validateParent(request.parentCategoryId(), request.menuId());
        MenuCategory saved = categories.save(new MenuCategory(
                request.menuId(), request.parentCategoryId(), request.nameEn(), request.nameAr(), request.sortOrder()));
        record(saved, context, user, "menu.category.created");
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public MenuCategoryResponse update(
            UUID categoryId, UpdateMenuCategoryRequest request, CurrentUser user) {
        Objects.requireNonNull(request);
        MenuCategory category = category(categoryId);
        Context context = context(category.getMenuId(), user, "menu.manage");
        requireVersion(category, request.version());
        validateParent(request.parentCategoryId(), category.getMenuId());
        category.rename(request.nameEn(), request.nameAr());
        category.moveUnder(request.parentCategoryId());
        category.changeSortOrder(request.sortOrder());
        MenuCategory saved = categories.save(category);
        record(saved, context, user, "menu.category.updated");
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public List<MenuCategoryResponse> reorder(
            UUID menuId, ReorderMenuCategoriesRequest request, CurrentUser user) {
        Objects.requireNonNull(request);
        Context context = context(menuId, user, "menu.manage");
        HashSet<UUID> seen = new HashSet<>();
        List<MenuCategory> reordered = request.categories().stream().map(entry -> {
            if (!seen.add(entry.categoryId())) throw new IllegalArgumentException("Duplicate categoryId");
            MenuCategory category = category(entry.categoryId());
            if (!menuId.equals(category.getMenuId())) throw NotFoundOrAccessDeniedException.forResource("menu_category");
            requireVersion(category, entry.version());
            validateParent(entry.parentCategoryId(), menuId);
            category.moveUnder(entry.parentCategoryId());
            category.changeSortOrder(entry.sortOrder());
            return category;
        }).toList();
        List<MenuCategory> saved = categories.saveAll(reordered);
        audit.record(AuditCommand.of(
                context.brand().getIkalCompanyId(), context.brand().getLegalEntityId(),
                context.brand().getId(), user.userId(), "menu.category.reordered", "MENU", menuId));
        return mapper.toResponses(saved);
    }

    @Override
    @Transactional
    public MenuCategoryResponse activate(UUID categoryId, CurrentUser user) {
        return changeStatus(categoryId, null, true, user);
    }

    @Override
    @Transactional
    public MenuCategoryResponse deactivate(UUID categoryId, String reason, CurrentUser user) {
        return changeStatus(categoryId, reason, false, user);
    }

    private MenuCategoryResponse changeStatus(UUID id, String reason, boolean activate, CurrentUser user) {
        MenuCategory category = category(id);
        Context context = context(category.getMenuId(), user, "menu.manage");
        if (activate) category.activate(); else category.deactivate(reason);
        MenuCategory saved = categories.save(category);
        record(saved, context, user, activate ? "menu.category.activated" : "menu.category.deactivated");
        return mapper.toResponse(saved);
    }

    private Context context(UUID menuId, CurrentUser user, String permission) {
        Objects.requireNonNull(user);
        Menu menu = menus.findAccessibleById(Objects.requireNonNull(menuId))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu"));
        Brand brand = brands.findAccessibleById(menu.getBrandId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu"));
        if (!brand.belongsToIkalCompany(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("menu");
        }
        if (!permissions.hasPermission(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()))) {
            permissions.require(user, permission, RequiredScope.brand(brand.getId()));
        }
        return new Context(menu, brand);
    }

    private MenuCategory category(UUID id) {
        return categories.findAccessibleById(Objects.requireNonNull(id))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu_category"));
    }

    private void validateParent(UUID parentId, UUID menuId) {
        if (parentId == null) return;
        MenuCategory parent = category(parentId);
        if (!menuId.equals(parent.getMenuId())) {
            throw NotFoundOrAccessDeniedException.forResource("menu_category");
        }
    }

    private static void requireVersion(MenuCategory category, Long expected) {
        if (!Objects.equals(category.getVersion(), expected)) {
            throw new OptimisticLockException("Menu category version is stale");
        }
    }

    private void record(MenuCategory category, Context context, CurrentUser user, String action) {
        audit.record(AuditCommand.of(
                context.brand().getIkalCompanyId(), context.brand().getLegalEntityId(),
                context.brand().getId(), user.userId(), action, "MENU_CATEGORY", category.getId()));
    }

    private record Context(Menu menu, Brand brand) {
    }
}
