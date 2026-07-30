package com.ikal.ops.menu.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.dto.CreateMenuCommand;
import com.ikal.ops.menu.dto.MenuResponse;
import com.ikal.ops.menu.dto.MenuSearchQuery;
import com.ikal.ops.menu.dto.UpdateMenuCommand;
import com.ikal.ops.menu.mapper.MenuMapper;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DefaultMenuManagementService implements MenuManagementService {
    private static final String MENU_READ = "menu.read";
    private static final String MENU_MANAGE = "menu.manage";

    private final MenuRepository menuRepository;
    private final BrandRepository brandRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final MenuMapper menuMapper;

    public DefaultMenuManagementService(
            MenuRepository menuRepository,
            BrandRepository brandRepository,
            PermissionService permissionService,
            AuditService auditService,
            MenuMapper menuMapper) {
        this.menuRepository = Objects.requireNonNull(menuRepository, "menuRepository is required");
        this.brandRepository = Objects.requireNonNull(brandRepository, "brandRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.menuMapper = Objects.requireNonNull(menuMapper, "menuMapper is required");
    }

    @Override
    @Transactional
    public MenuResponse createMenu(CreateMenuCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser requiredUser = requireUser(user);
        Brand brand = loadBrand(command.brandId());
        requireCompany(brand, requiredUser);
        requireManage(requiredUser, brand);

        Menu saved = menuRepository.save(new Menu(brand.getId(), command.nameEn(), command.nameAr()));
        audit(saved, brand, requiredUser, "menu.created");
        return menuMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public MenuResponse updateMenu(UUID id, UpdateMenuCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser requiredUser = requireUser(user);
        Menu menu = loadMenu(id);
        Brand brand = loadBrand(menu.getBrandId());
        requireCompany(brand, requiredUser);
        requireManage(requiredUser, brand);

        menu.rename(command.nameEn(), command.nameAr());
        Menu saved = menuRepository.save(menu);
        audit(saved, brand, requiredUser, "menu.updated");
        return menuMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public MenuResponse activateMenu(UUID id, CurrentUser user) {
        return changeStatus(id, null, true, user);
    }

    @Override
    @Transactional
    public MenuResponse deactivateMenu(UUID id, String reason, CurrentUser user) {
        return changeStatus(id, reason, false, user);
    }

    @Override
    @Transactional(readOnly = true)
    public MenuResponse getMenu(UUID id, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        Menu menu = loadMenu(id);
        Brand brand = loadBrand(menu.getBrandId());
        requireCompany(brand, requiredUser);
        requireRead(requiredUser, brand);
        return menuMapper.toResponse(menu);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> searchMenus(MenuSearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        CurrentUser requiredUser = requireUser(user);
        Brand brand = loadBrand(query.brandId());
        requireCompany(brand, requiredUser);
        requireRead(requiredUser, brand);
        return menuMapper.toResponses(menuRepository.searchAccessible(
                brand.getId(), query.status(), optionalText(query.query())));
    }

    private MenuResponse changeStatus(UUID id, String reason, boolean activate, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        Menu menu = loadMenu(id);
        Brand brand = loadBrand(menu.getBrandId());
        requireCompany(brand, requiredUser);
        requireManage(requiredUser, brand);
        MenuStatus before = menu.getStatus();
        if (activate) {
            menu.activate();
        } else {
            menu.deactivate(reason);
        }
        if (menu.getStatus() == before) {
            return menuMapper.toResponse(menu);
        }
        Menu saved = menuRepository.save(menu);
        audit(saved, brand, requiredUser, activate ? "menu.activated" : "menu.deactivated");
        return menuMapper.toResponse(saved);
    }

    private Menu loadMenu(UUID id) {
        Objects.requireNonNull(id, "id is required");
        return menuRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Menu not found"));
    }

    private Brand loadBrand(UUID id) {
        Objects.requireNonNull(id, "brandId is required");
        return brandRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
    }

    private void requireRead(CurrentUser user, Brand brand) {
        if (permissionService.hasPermission(
                user, MENU_READ, RequiredScope.ikalCompany(brand.getIkalCompanyId()))) {
            return;
        }
        permissionService.require(user, MENU_READ, RequiredScope.brand(brand.getId()));
    }

    private void requireManage(CurrentUser user, Brand brand) {
        if (permissionService.hasPermission(
                user, MENU_MANAGE, RequiredScope.ikalCompany(brand.getIkalCompanyId()))) {
            return;
        }
        permissionService.require(user, MENU_MANAGE, RequiredScope.brand(brand.getId()));
    }

    private static void requireCompany(Brand brand, CurrentUser user) {
        if (!brand.belongsToIkalCompany(user.ikalCompanyId()) && !user.isCeo()) {
            throw new IllegalArgumentException("Brand not found");
        }
    }

    private static CurrentUser requireUser(CurrentUser user) {
        return Objects.requireNonNull(user, "user is required");
    }

    private void audit(Menu menu, Brand brand, CurrentUser user, String action) {
        auditService.record(AuditCommand.of(
                brand.getIkalCompanyId(),
                brand.getLegalEntityId(),
                brand.getId(),
                user.userId(),
                action,
                "MENU",
                menu.getId()));
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
