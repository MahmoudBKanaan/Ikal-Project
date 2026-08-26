package com.ikal.ops.menu.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemSpecificationGroup;
import com.ikal.ops.menu.domain.SpecificationGroup;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.MenuItemSpecificationGroupRepository;
import com.ikal.ops.menu.repository.SpecificationGroupOptionRepository;
import com.ikal.ops.menu.repository.SpecificationGroupRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Optional;
import java.lang.reflect.Field;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ModifierSpecificationManagementControllerTest {
    @Mock private SpecificationGroupRepository groups;
    @Mock private SpecificationGroupOptionRepository options;
    @Mock private MenuItemSpecificationGroupRepository assignments;
    @Mock private MenuItemRepository items;
    @Mock private BrandRepository brands;
    @Mock private PermissionService permissions;

    @Test
    void restoresASoftDeletedSpecificationAssignmentInsteadOfInsertingADuplicate()
            throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                userId, companyId, "manager", Set.of("menu.modifier.manage"), Set.of());
        MenuItem item = org.mockito.Mockito.mock(MenuItem.class);
        Brand brand = org.mockito.Mockito.mock(Brand.class);
        SpecificationGroup group = org.mockito.Mockito.mock(SpecificationGroup.class);
        MenuItemSpecificationGroup deleted =
                new MenuItemSpecificationGroup(itemId, groupId, 0);
        setId(deleted, UUID.randomUUID());
        deleted.markCreated(userId);
        deleted.markDeleted(userId);

        when(items.findAccessibleById(itemId)).thenReturn(Optional.of(item));
        when(item.getBrandId()).thenReturn(brandId);
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(companyId)).thenReturn(true);
        when(permissions.hasPermission(
                user, "menu.modifier.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(groups.findAccessibleById(groupId)).thenReturn(Optional.of(group));
        when(group.getBrandId()).thenReturn(brandId);
        when(assignments.findAnyByMenuItemIdAndGroupId(itemId, groupId))
                .thenReturn(Optional.of(deleted));
        when(assignments.save(deleted)).thenReturn(deleted);
        SpecificationGroupManagementController controller =
                new SpecificationGroupManagementController(
                        groups, options, assignments, items, brands, permissions);

        controller.assign(
                itemId,
                groupId,
                new SpecificationGroupManagementController.AssignmentRequest(4),
                user);

        ArgumentCaptor<MenuItemSpecificationGroup> saved =
                ArgumentCaptor.forClass(MenuItemSpecificationGroup.class);
        verify(assignments).save(saved.capture());
        assertThat(saved.getValue()).isSameAs(deleted);
        assertThat(saved.getValue().isDeleted()).isFalse();
        assertThat(saved.getValue().getSortOrder()).isEqualTo(4);
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
