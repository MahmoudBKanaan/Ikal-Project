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
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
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
    private final FileAssetRepository fileAssets;

    public DefaultMenuCategoryManagementService(
            MenuCategoryRepository categories,
            MenuRepository menus,
            BrandRepository brands,
            PermissionService permissions,
            AuditService audit,
            MenuCategoryMapper mapper,
            FileAssetRepository fileAssets) {
        this.categories = Objects.requireNonNull(categories);
        this.menus = Objects.requireNonNull(menus);
        this.brands = Objects.requireNonNull(brands);
        this.permissions = Objects.requireNonNull(permissions);
        this.audit = Objects.requireNonNull(audit);
        this.mapper = Objects.requireNonNull(mapper);
        this.fileAssets = Objects.requireNonNull(fileAssets);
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
        validateIcon(request.iconFileId(), context.brand());
        validateParent(request.parentCategoryId(), request.menuId());
        requireUniqueSiblingOrder(
                request.menuId(), null, request.parentCategoryId(), request.sortOrder());
        MenuCategory saved = categories.save(new MenuCategory(
                request.menuId(), request.parentCategoryId(), request.nameEn(), request.nameAr(),
                request.sortOrder(), request.iconFileId()));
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
        validateIcon(request.iconFileId(), context.brand());
        requireVersion(category, request.version());
        validateParent(request.parentCategoryId(), category.getMenuId());
        validateTree(category.getMenuId(), Map.of(
                category.getId(), new Placement(request.parentCategoryId(), request.sortOrder())));
        category.rename(request.nameEn(), request.nameAr());
        category.changeIcon(request.iconFileId());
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
        Map<UUID, Placement> proposed = new HashMap<>();
        List<MenuCategory> reordered = request.categories().stream().map(entry -> {
            if (!seen.add(entry.categoryId())) throw new IllegalArgumentException("Duplicate categoryId");
            MenuCategory category = category(entry.categoryId());
            if (!menuId.equals(category.getMenuId())) throw NotFoundOrAccessDeniedException.forResource("menu_category");
            requireVersion(category, entry.version());
            validateParent(entry.parentCategoryId(), menuId);
            proposed.put(entry.categoryId(), new Placement(entry.parentCategoryId(), entry.sortOrder()));
            return category;
        }).toList();
        validateTree(menuId, proposed);
        reordered.forEach(category -> {
            Placement placement = proposed.get(category.getId());
            category.moveUnder(placement.parentId());
            category.changeSortOrder(placement.sortOrder());
        });
        List<MenuCategory> saved = categories.saveAll(reordered);
        audit.record(AuditCommand.of(
                context.brand().getIkalCompanyId(), context.brand().getLegalEntityId(),
                context.brand().getId(), user.userId(), "menu.category.reordered", "MENU", menuId));
        return mapper.toResponses(saved);
    }

    @Override
    @Transactional
    public MenuCategoryResponse activate(UUID categoryId, Long version, CurrentUser user) {
        return changeStatus(categoryId, null, version, true, user);
    }

    @Override
    @Transactional
    public MenuCategoryResponse deactivate(
            UUID categoryId, String reason, Long version, CurrentUser user) {
        return changeStatus(categoryId, reason, version, false, user);
    }

    private MenuCategoryResponse changeStatus(
            UUID id, String reason, Long version, boolean activate, CurrentUser user) {
        MenuCategory category = category(id);
        Context context = context(category.getMenuId(), user, "menu.manage");
        requireVersion(category, version);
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
        if (!hasScope(user, permission, brand)) {
            throw NotFoundOrAccessDeniedException.forResource("menu");
        }
        return new Context(menu, brand);
    }

    private MenuCategory category(UUID id) {
        return categories.findAccessibleById(Objects.requireNonNull(id))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu_category"));
    }

    private void validateIcon(String iconFileId, Brand brand) {
        if (!StringUtils.hasText(iconFileId)) return;
        final UUID fileId;
        try {
            fileId = UUID.fromString(iconFileId.trim());
        } catch (IllegalArgumentException exception) {
            throw NotFoundOrAccessDeniedException.forResource("category icon");
        }
        FileAsset file = fileAssets.findAccessibleByIdAndIkalCompanyId(
                        fileId, brand.getIkalCompanyId())
                .filter(asset -> asset.getPurpose() == FilePurpose.CATEGORY_ICON)
                .filter(asset -> asset.getBrandId() == null
                        || brand.getId().equals(asset.getBrandId()))
                .filter(asset -> "image/webp".equals(asset.getContentType()))
                .filter(asset -> asset.getSizeBytes() <= 1024L * 1024L)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("category icon"));
        if (file.isVirusScanPending()) throw UploadException.scanPending();
        if (!file.hasPassedVirusScan()) throw UploadException.scanFailed();
    }

    private void validateParent(UUID parentId, UUID menuId) {
        if (parentId == null) return;
        MenuCategory parent = category(parentId);
        if (!menuId.equals(parent.getMenuId())) {
            throw NotFoundOrAccessDeniedException.forResource("menu_category");
        }
    }

    private void requireUniqueSiblingOrder(
            UUID menuId, UUID categoryId, UUID parentId, Integer sortOrder) {
        boolean duplicate = categories.searchAccessible(menuId, null, null, null).stream()
                .filter(category -> !Objects.equals(category.getId(), categoryId))
                .anyMatch(category -> Objects.equals(category.getParentCategoryId(), parentId)
                        && Objects.equals(category.getSortOrder(), sortOrder));
        if (duplicate) {
            throw new IllegalArgumentException("sortOrder must be unique within the parent category");
        }
    }

    private void validateTree(UUID menuId, Map<UUID, Placement> proposed) {
        List<MenuCategory> existing = categories.searchAccessible(menuId, null, null, null);
        Map<UUID, Placement> placements = new HashMap<>();
        existing.forEach(category -> placements.put(
                category.getId(),
                proposed.getOrDefault(
                        category.getId(),
                        new Placement(category.getParentCategoryId(), category.getSortOrder()))));
        if (!placements.keySet().containsAll(proposed.keySet())) {
            throw NotFoundOrAccessDeniedException.forResource("menu_category");
        }
        Set<SiblingPosition> positions = new HashSet<>();
        for (Map.Entry<UUID, Placement> entry : placements.entrySet()) {
            UUID parentId = entry.getValue().parentId();
            if (parentId != null && !placements.containsKey(parentId)) {
                throw NotFoundOrAccessDeniedException.forResource("menu_category");
            }
            if (!positions.add(new SiblingPosition(parentId, entry.getValue().sortOrder()))) {
                throw new IllegalArgumentException("sortOrder must be unique within the parent category");
            }
            detectCycle(entry.getKey(), placements, new HashSet<>());
        }
    }

    private static void detectCycle(
            UUID categoryId, Map<UUID, Placement> placements, Set<UUID> ancestors) {
        if (!ancestors.add(categoryId)) {
            throw new IllegalArgumentException("Menu category hierarchy contains a cycle");
        }
        UUID parentId = placements.get(categoryId).parentId();
        if (parentId != null) detectCycle(parentId, placements, ancestors);
        ancestors.remove(categoryId);
    }

    private static boolean hasScope(CurrentUser user, String permission, Brand brand) {
        return user.hasPermission(permission)
                && (hasExplicitCompanyScope(user, brand.getIkalCompanyId())
                    || user.hasScope(com.ikal.ops.security.ScopeType.BRAND, brand.getId()));
    }

    private static boolean hasExplicitCompanyScope(CurrentUser user, UUID companyId) {
        return user.isCeo() || user.scopes().stream()
                .anyMatch(scope -> scope.type() == com.ikal.ops.security.ScopeType.IKAL_COMPANY
                        && scope.resourceId().equals(companyId));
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

    private record Placement(UUID parentId, Integer sortOrder) {}

    private record SiblingPosition(UUID parentId, Integer sortOrder) {}
}
