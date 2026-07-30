package com.ikal.ops.menu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemClarification;
import com.ikal.ops.menu.domain.MenuItemClarificationType;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.dto.ClarifyMenuItemsCommand;
import com.ikal.ops.menu.mapper.MenuItemClarificationMapper;
import com.ikal.ops.menu.mapper.MenuItemMapper;
import com.ikal.ops.menu.repository.MenuItemClarificationRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.product.domain.ProductVariant;
import com.ikal.ops.product.repository.ProductVariantRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultMenuItemAdminServiceTest {
    @Mock private MenuItemRepository itemRepository;
    @Mock private MenuItemClarificationRepository clarificationRepository;
    @Mock private ProductVariantRepository variantRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private MenuItemMapper itemMapper;
    @Mock private MenuItemClarificationMapper clarificationMapper;

    private DefaultMenuItemAdminService service;
    private UUID companyId;
    private UUID brandId;
    private CurrentUser user;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        user = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "menu-admin",
                Set.of("menu.manage"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        service = new DefaultMenuItemAdminService(
                itemRepository,
                clarificationRepository,
                variantRepository,
                permissionService,
                auditService,
                itemMapper,
                clarificationMapper);
    }

    @Test
    void marksItemsAsDuplicateOrAliasWithoutMutatingThem() throws Exception {
        MenuItem source = item(null, "Americano Coffee");
        MenuItem target = item(null, "American Coffee");
        stubItems(source, target);
        when(clarificationRepository.save(any(MenuItemClarification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.clarify(
                source.getId(),
                new ClarifyMenuItemsCommand(
                        target.getId(), null, null, MenuItemClarificationType.DUPLICATE, "Reviewed"),
                user);
        service.clarify(
                source.getId(),
                new ClarifyMenuItemsCommand(
                        target.getId(), null, null, MenuItemClarificationType.ALIAS, "Alias reviewed"),
                user);

        assertThat(source.getStatus()).isEqualTo(MenuItemStatus.ACTIVE);
        assertThat(target.getStatus()).isEqualTo(MenuItemStatus.ACTIVE);
        verify(permissionService, times(2))
                .require(user, "menu.manage", RequiredScope.brand(brandId));
        verify(clarificationRepository, times(2)).save(any(MenuItemClarification.class));
        verify(auditService, times(2)).record(any());
    }

    @Test
    void validatesVariantOwnershipForSeparateSku() throws Exception {
        UUID sourceProductId = UUID.randomUUID();
        UUID targetProductId = UUID.randomUUID();
        MenuItem source = item(sourceProductId, "Americano Coffee");
        MenuItem target = item(targetProductId, "American Coffee");
        ProductVariant sourceVariant = variant(sourceProductId, "COFFEE-AMERICANO");
        ProductVariant targetVariant = variant(targetProductId, "COFFEE-AMERICAN");
        stubItems(source, target);
        when(variantRepository.findAccessibleById(sourceVariant.getId()))
                .thenReturn(Optional.of(sourceVariant));
        when(variantRepository.findAccessibleById(targetVariant.getId()))
                .thenReturn(Optional.of(targetVariant));
        when(clarificationRepository.save(any(MenuItemClarification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.clarify(
                source.getId(),
                new ClarifyMenuItemsCommand(
                        target.getId(),
                        sourceVariant.getId(),
                        targetVariant.getId(),
                        MenuItemClarificationType.SEPARATE_SKU,
                        "SKU identity differs"),
                user);

        verify(clarificationRepository).save(any(MenuItemClarification.class));
        verify(auditService).record(any());
    }

    @Test
    void rejectsCrossBrandClarification() throws Exception {
        MenuItem source = item(null, "Source");
        MenuItem target = item(null, "Target", UUID.randomUUID());
        stubItems(source, target);

        assertThatThrownBy(() -> service.clarify(
                        source.getId(),
                        new ClarifyMenuItemsCommand(
                                target.getId(), null, null, MenuItemClarificationType.ALIAS, "Alias"),
                        user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("menu item clarification requires the same brand");
    }

    @Test
    void marksItemInactiveWithPermissionAndAudit() throws Exception {
        MenuItem item = item(null, "Unavailable coffee");
        when(itemRepository.findAccessibleById(item.getId())).thenReturn(Optional.of(item));
        when(itemRepository.save(item)).thenReturn(item);

        service.markInactive(item.getId(), "Admin marked duplicate inactive", user);

        assertThat(item.getStatus()).isEqualTo(MenuItemStatus.INACTIVE);
        verify(permissionService).require(user, "menu.manage", RequiredScope.brand(brandId));
        verify(itemRepository).save(item);
        verify(auditService).record(any());
    }

    private void stubItems(MenuItem source, MenuItem target) {
        when(itemRepository.findAccessibleById(source.getId())).thenReturn(Optional.of(source));
        when(itemRepository.findAccessibleById(target.getId())).thenReturn(Optional.of(target));
    }

    private MenuItem item(UUID productId, String name) throws Exception {
        return item(productId, name, brandId);
    }

    private MenuItem item(UUID productId, String name, UUID ownerBrandId) throws Exception {
        MenuItem item = new MenuItem(
                companyId,
                ownerBrandId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                productId,
                name,
                name + " Arabic",
                name + " description",
                name + " Arabic description",
                null,
                5,
                null);
        setId(item, UUID.randomUUID());
        return item;
    }

    private static ProductVariant variant(UUID productId, String sku) throws Exception {
        ProductVariant variant = new ProductVariant(productId, sku, sku + " Arabic", sku);
        setId(variant, UUID.randomUUID());
        return variant;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
