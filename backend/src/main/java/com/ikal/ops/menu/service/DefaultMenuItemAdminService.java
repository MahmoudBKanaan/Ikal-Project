package com.ikal.ops.menu.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemClarification;
import com.ikal.ops.menu.domain.MenuItemClarificationType;
import com.ikal.ops.menu.dto.ClarifyMenuItemsCommand;
import com.ikal.ops.menu.dto.MenuItemClarificationResponse;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.mapper.MenuItemClarificationMapper;
import com.ikal.ops.menu.mapper.MenuItemMapper;
import com.ikal.ops.menu.repository.MenuItemClarificationRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.product.domain.ProductVariant;
import com.ikal.ops.product.repository.ProductVariantRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import jakarta.persistence.EntityNotFoundException;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultMenuItemAdminService implements MenuItemAdminService {
    private static final String MENU_MANAGE = "menu.manage";

    private final MenuItemRepository menuItemRepository;
    private final MenuItemClarificationRepository clarificationRepository;
    private final ProductVariantRepository productVariantRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final MenuItemMapper menuItemMapper;
    private final MenuItemClarificationMapper clarificationMapper;

    public DefaultMenuItemAdminService(
            MenuItemRepository menuItemRepository,
            MenuItemClarificationRepository clarificationRepository,
            ProductVariantRepository productVariantRepository,
            PermissionService permissionService,
            AuditService auditService,
            MenuItemMapper menuItemMapper,
            MenuItemClarificationMapper clarificationMapper) {
        this.menuItemRepository = Objects.requireNonNull(menuItemRepository);
        this.clarificationRepository = Objects.requireNonNull(clarificationRepository);
        this.productVariantRepository = Objects.requireNonNull(productVariantRepository);
        this.permissionService = Objects.requireNonNull(permissionService);
        this.auditService = Objects.requireNonNull(auditService);
        this.menuItemMapper = Objects.requireNonNull(menuItemMapper);
        this.clarificationMapper = Objects.requireNonNull(clarificationMapper);
    }

    @Override
    @Transactional
    public MenuItemClarificationResponse clarify(
            UUID sourceMenuItemId, ClarifyMenuItemsCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser requiredUser = Objects.requireNonNull(user, "currentUser is required");
        MenuItem source = loadItem(sourceMenuItemId);
        MenuItem target = loadItem(command.targetMenuItemId());
        requireSameOwnership(source, target, requiredUser);
        permissionService.require(requiredUser, MENU_MANAGE, RequiredScope.brand(source.getBrandId()));
        validateVariantOwnership(source, target, command);

        MenuItemClarification saved = clarificationRepository.save(new MenuItemClarification(
                source.getId(),
                target.getId(),
                command.sourceProductVariantId(),
                command.targetProductVariantId(),
                command.clarificationType(),
                command.reason()));
        auditService.record(AuditCommand.of(
                        source.getIkalCompanyId(),
                        null,
                        source.getBrandId(),
                        requiredUser.userId(),
                        "menu.item.clarified."
                                + command.clarificationType().name().toLowerCase(Locale.ROOT),
                        "MENU_ITEM_CLARIFICATION",
                        saved.getId())
                .withDetails("{\"sourceMenuItemId\":\"" + source.getId()
                        + "\",\"targetMenuItemId\":\"" + target.getId() + "\"}"));
        return clarificationMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public MenuItemResponse markInactive(UUID menuItemId, String reason, CurrentUser user) {
        CurrentUser requiredUser = Objects.requireNonNull(user, "currentUser is required");
        MenuItem item = loadItem(menuItemId);
        requireCompany(item, requiredUser);
        permissionService.require(requiredUser, MENU_MANAGE, RequiredScope.brand(item.getBrandId()));
        item.deactivate(reason);
        MenuItem saved = menuItemRepository.save(item);
        auditService.record(AuditCommand.of(
                saved.getIkalCompanyId(),
                null,
                saved.getBrandId(),
                requiredUser.userId(),
                "menu.item.deactivated",
                "MENU_ITEM",
                saved.getId()));
        return menuItemMapper.toResponse(saved);
    }

    private void validateVariantOwnership(
            MenuItem source, MenuItem target, ClarifyMenuItemsCommand command) {
        if (command.clarificationType() != MenuItemClarificationType.SEPARATE_SKU) {
            return;
        }
        ProductVariant sourceVariant = loadVariant(command.sourceProductVariantId());
        ProductVariant targetVariant = loadVariant(command.targetProductVariantId());
        if (!Objects.equals(source.getProductId(), sourceVariant.getProductId())) {
            throw new IllegalArgumentException("source variant does not belong to source item product");
        }
        if (!Objects.equals(target.getProductId(), targetVariant.getProductId())) {
            throw new IllegalArgumentException("target variant does not belong to target item product");
        }
    }

    private MenuItem loadItem(UUID id) {
        Objects.requireNonNull(id, "menuItemId is required");
        return menuItemRepository.findAccessibleById(id)
                .orElseThrow(() -> new EntityNotFoundException("Menu item not found"));
    }

    private ProductVariant loadVariant(UUID id) {
        Objects.requireNonNull(id, "productVariantId is required");
        return productVariantRepository.findAccessibleById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product variant not found"));
    }

    private static void requireSameOwnership(MenuItem source, MenuItem target, CurrentUser user) {
        requireCompany(source, user);
        requireCompany(target, user);
        if (!source.getBrandId().equals(target.getBrandId())) {
            throw new IllegalArgumentException("menu item clarification requires the same brand");
        }
    }

    private static void requireCompany(MenuItem item, CurrentUser user) {
        if (!item.getIkalCompanyId().equals(user.ikalCompanyId())) {
            throw new IllegalArgumentException("menu item belongs to a different company");
        }
    }
}
