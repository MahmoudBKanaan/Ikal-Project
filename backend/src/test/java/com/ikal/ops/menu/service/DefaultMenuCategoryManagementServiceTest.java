package com.ikal.ops.menu.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.dto.ReorderMenuCategoriesRequest;
import com.ikal.ops.menu.mapper.MenuCategoryMapper;
import com.ikal.ops.menu.repository.MenuCategoryRepository;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import jakarta.persistence.OptimisticLockException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultMenuCategoryManagementServiceTest {
    @Mock private MenuCategoryRepository categories;
    @Mock private MenuRepository menus;
    @Mock private BrandRepository brands;
    @Mock private PermissionService permissions;
    @Mock private AuditService audit;
    @Mock private MenuCategoryMapper mapper;
    @Mock private FileAssetRepository fileAssets;

    private DefaultMenuCategoryManagementService service;
    private UUID companyId;
    private UUID brandId;
    private UUID menuId;
    private CurrentUser user;

    @BeforeEach
    void setUp() throws Exception {
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        menuId = UUID.randomUUID();
        Brand brand = new Brand(companyId, "Brand", "علامة", "BRAND", BrandType.RESTAURANT);
        set(brand, "id", brandId);
        Menu menu = new Menu(brandId, "Menu", "قائمة");
        set(menu, "id", menuId);
        user = new CurrentUser(
                UUID.randomUUID(), companyId, "menu-manager",
                Set.of("menu.read", "menu.manage"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));
        when(menus.findAccessibleById(menuId)).thenReturn(Optional.of(menu));
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        service = new DefaultMenuCategoryManagementService(
                categories, menus, brands, permissions, audit, mapper, fileAssets);
    }

    @Test
    void rejectsAncestorCycleDuringReorder() throws Exception {
        MenuCategory root = category(null, 0, 1L);
        MenuCategory child = category(root.getId(), 0, 2L);
        when(categories.findAccessibleById(root.getId())).thenReturn(Optional.of(root));
        when(categories.findAccessibleById(child.getId())).thenReturn(Optional.of(child));
        when(categories.searchAccessible(menuId, null, null, null)).thenReturn(List.of(root, child));
        ReorderMenuCategoriesRequest request = new ReorderMenuCategoriesRequest(List.of(
                new ReorderMenuCategoriesRequest.Entry(root.getId(), child.getId(), 0, 1L)));

        assertThatThrownBy(() -> service.reorder(menuId, request, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Menu category hierarchy contains a cycle");
    }

    @Test
    void rejectsDuplicateSiblingOrder() throws Exception {
        MenuCategory first = category(null, 0, 1L);
        MenuCategory second = category(null, 1, 1L);
        when(categories.findAccessibleById(second.getId())).thenReturn(Optional.of(second));
        when(categories.searchAccessible(menuId, null, null, null)).thenReturn(List.of(first, second));
        ReorderMenuCategoriesRequest request = new ReorderMenuCategoriesRequest(List.of(
                new ReorderMenuCategoriesRequest.Entry(second.getId(), null, 0, 1L)));

        assertThatThrownBy(() -> service.reorder(menuId, request, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sortOrder must be unique within the parent category");
    }

    @Test
    void rejectsStaleLifecycleMutation() throws Exception {
        MenuCategory category = category(null, 0, 4L);
        when(categories.findAccessibleById(category.getId())).thenReturn(Optional.of(category));

        assertThatThrownBy(() -> service.deactivate(category.getId(), "seasonal", 3L, user))
                .isInstanceOf(OptimisticLockException.class)
                .hasMessage("Menu category version is stale");
    }

    @Test
    void concealsMenuOutsideExactBrandScope() {
        CurrentUser otherBrandUser = new CurrentUser(
                UUID.randomUUID(), companyId, "other-brand",
                Set.of("menu.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, UUID.randomUUID())));

        assertThatThrownBy(() -> service.search(menuId, null, null, null, otherBrandUser))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("menu.not_found_or_access_denied");
    }

    private MenuCategory category(UUID parentId, int sortOrder, long version) throws Exception {
        MenuCategory category = new MenuCategory(menuId, parentId, "Category", "فئة", sortOrder);
        set(category, "id", UUID.randomUUID());
        set(category, "version", version);
        return category;
    }

    private static void set(BaseEntity entity, String fieldName, Object value) throws Exception {
        Field field = BaseEntity.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(entity, value);
    }
}
