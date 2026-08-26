package com.ikal.ops.menu.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.menu.domain.BranchAvailability;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.dto.BranchAvailabilityResponse;
import com.ikal.ops.menu.dto.SetBranchAvailabilityCommand;
import com.ikal.ops.menu.mapper.BranchAvailabilityMapper;
import com.ikal.ops.menu.repository.BranchAvailabilityRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultAvailabilityService implements AvailabilityService {
    private static final String MENU_READ = "menu.read";
    private static final String MENU_AVAILABILITY_MANAGE = "menu.availability.manage";

    private final BranchAvailabilityRepository availabilityRepository;
    private final MenuItemRepository itemRepository;
    private final OutletRepository outletRepository;
    private final KitchenRepository kitchenRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final BranchAvailabilityMapper mapper;

    public DefaultAvailabilityService(
            BranchAvailabilityRepository availabilityRepository,
            MenuItemRepository itemRepository,
            OutletRepository outletRepository,
            KitchenRepository kitchenRepository,
            PermissionService permissionService,
            AuditService auditService,
            BranchAvailabilityMapper mapper) {
        this.availabilityRepository = Objects.requireNonNull(
                availabilityRepository, "availabilityRepository is required");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.outletRepository = Objects.requireNonNull(outletRepository, "outletRepository is required");
        this.kitchenRepository = Objects.requireNonNull(kitchenRepository, "kitchenRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.mapper = Objects.requireNonNull(mapper, "mapper is required");
    }

    @Override
    @Transactional
    public BranchAvailabilityResponse setAvailability(
            SetBranchAvailabilityCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(command.menuItemId());
        Outlet outlet = loadOutlet(command.outletId());
        requireOwnership(item, outlet, requiredUser);
        Kitchen kitchen = command.available()
                ? loadAvailableKitchen(command.kitchenId(), outlet)
                : null;
        permissionService.require(
                requiredUser, MENU_AVAILABILITY_MANAGE, RequiredScope.brand(item.getBrandId()));

        BranchAvailability availability = availabilityRepository
                .findAccessibleByMenuItemIdAndOutletId(item.getId(), outlet.getId())
                .orElseGet(() -> new BranchAvailability(
                        item.getId(), outlet.getId(), kitchen == null ? null : kitchen.getId(), command.available(),
                        command.unavailableReasonEn(), command.unavailableReasonAr()));
        Boolean previousAvailable = availability.getId() == null
                ? null : availability.isAvailable();
        boolean reasonsChanged = availability.getId() != null
                && (!Objects.equals(availability.getUnavailableReasonEn(), normalizedReason(
                        command.available(), command.unavailableReasonEn()))
                || !Objects.equals(availability.getUnavailableReasonAr(), normalizedReason(
                        command.available(), command.unavailableReasonAr())));
        boolean changed = differs(availability, command);
        if (availability.getId() != null && changed) {
            availability.changeAvailability(
                    command.available(), kitchen == null ? null : kitchen.getId(),
                    command.unavailableReasonEn(), command.unavailableReasonAr());
        }
        if (availability.getId() != null && !changed) {
            return mapper.toResponse(availability);
        }
        BranchAvailability saved = availabilityRepository.save(availability);
        auditService.recordMenuAvailabilityChanged(
                item.getIkalCompanyId(), item.getBrandId(), requiredUser.userId(), saved.getId(),
                item.getId(), outlet.getId(), previousAvailable, saved.isAvailable(), reasonsChanged);
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BranchAvailabilityResponse getAvailability(
            UUID menuItemId, UUID outletId, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(menuItemId);
        Outlet outlet = loadOutlet(outletId);
        requireOwnership(item, outlet, requiredUser);
        permissionService.require(requiredUser, MENU_READ, RequiredScope.brand(item.getBrandId()));
        BranchAvailability availability = availabilityRepository
                .findAccessibleByMenuItemIdAndOutletId(item.getId(), outlet.getId())
                .orElseThrow(() -> new IllegalArgumentException("Branch availability not found"));
        return mapper.toResponse(availability);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BranchAvailabilityResponse> listItemAvailability(
            UUID menuItemId, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(menuItemId);
        permissionService.require(requiredUser, MENU_READ, RequiredScope.brand(item.getBrandId()));
        return mapper.toResponses(
                availabilityRepository.findAccessibleByMenuItemId(item.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BranchAvailabilityResponse> listOutletAvailability(
            UUID outletId, Boolean available, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        Outlet outlet = loadOutlet(outletId);
        requireOutletCompany(outlet, requiredUser);
        permissionService.require(requiredUser, MENU_READ, RequiredScope.brand(outlet.getBrandId()));
        return mapper.toResponses(
                availabilityRepository.findAccessibleByOutletId(outlet.getId(), available));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAvailable(UUID menuItemId, UUID outletId, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(menuItemId);
        Outlet outlet = loadOutlet(outletId);
        requireOwnership(item, outlet, requiredUser);
        permissionService.require(requiredUser, MENU_READ, RequiredScope.brand(item.getBrandId()));
        return availabilityRepository
                .findAccessibleByMenuItemIdAndOutletId(item.getId(), outlet.getId())
                .map(BranchAvailability::isAvailable)
                .orElse(false);
    }

    private static boolean differs(
            BranchAvailability current, SetBranchAvailabilityCommand requested) {
        return current.isAvailable() != requested.available()
                || !Objects.equals(current.getKitchenId(), requested.kitchenId())
                || !Objects.equals(current.getUnavailableReasonEn(), normalizedReason(
                        requested.available(), requested.unavailableReasonEn()))
                || !Objects.equals(current.getUnavailableReasonAr(), normalizedReason(
                        requested.available(), requested.unavailableReasonAr()));
    }

    private static String normalizedReason(boolean available, String reason) {
        if (available || reason == null || reason.isBlank()) {
            return null;
        }
        return reason.trim();
    }

    private MenuItem loadItem(UUID id) {
        Objects.requireNonNull(id, "menuItemId is required");
        return itemRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
    }

    private Outlet loadOutlet(UUID id) {
        Objects.requireNonNull(id, "outletId is required");
        return outletRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Outlet not found"));
    }

    private Kitchen loadAvailableKitchen(UUID id, Outlet outlet) {
        Objects.requireNonNull(id, "kitchenId is required when available");
        return kitchenRepository.findAccessibleById(id)
                .filter(kitchen -> kitchen.belongsToIkalCompany(outlet.getIkalCompanyId()))
                .filter(kitchen -> kitchen.belongsToOutlet(outlet.getId()))
                .filter(kitchen -> kitchen.getStatus() == KitchenStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Selected kitchen is not active in the selected outlet"));
    }

    private static void requireOwnership(MenuItem item, Outlet outlet, CurrentUser user) {
        requireOutletCompany(outlet, user);
        if (!item.getIkalCompanyId().equals(outlet.getIkalCompanyId())
                || !item.getBrandId().equals(outlet.getBrandId())) {
            throw new IllegalArgumentException("Branch availability target not found");
        }
    }

    private static void requireOutletCompany(Outlet outlet, CurrentUser user) {
        if (!outlet.belongsToIkalCompany(user.ikalCompanyId()) && !user.isCeo()) {
            throw new IllegalArgumentException("Outlet not found");
        }
    }

    private static CurrentUser requireUser(CurrentUser user) {
        return Objects.requireNonNull(user, "user is required");
    }

}
