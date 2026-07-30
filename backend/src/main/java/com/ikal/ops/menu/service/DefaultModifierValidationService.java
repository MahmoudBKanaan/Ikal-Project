package com.ikal.ops.menu.service;

import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemModifierGroup;
import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.domain.ModifierGroup;
import com.ikal.ops.menu.domain.ModifierGroupStatus;
import com.ikal.ops.menu.domain.ModifierStatus;
import com.ikal.ops.menu.dto.ModifierValidationResult;
import com.ikal.ops.menu.dto.ValidatedModifier;
import com.ikal.ops.menu.repository.MenuItemModifierGroupRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.ModifierGroupRepository;
import com.ikal.ops.menu.repository.ModifierRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultModifierValidationService implements ModifierValidationService {
    private static final String MENU_READ = "menu.read";

    private final MenuItemRepository itemRepository;
    private final MenuItemModifierGroupRepository itemGroupRepository;
    private final ModifierGroupRepository groupRepository;
    private final ModifierRepository modifierRepository;
    private final PermissionService permissionService;

    public DefaultModifierValidationService(
            MenuItemRepository itemRepository,
            MenuItemModifierGroupRepository itemGroupRepository,
            ModifierGroupRepository groupRepository,
            ModifierRepository modifierRepository,
            PermissionService permissionService) {
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.itemGroupRepository = Objects.requireNonNull(
                itemGroupRepository, "itemGroupRepository is required");
        this.groupRepository = Objects.requireNonNull(groupRepository, "groupRepository is required");
        this.modifierRepository = Objects.requireNonNull(
                modifierRepository, "modifierRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
    }

    @Override
    @Transactional(readOnly = true)
    public ModifierValidationResult validateSelections(
            UUID menuItemId, List<UUID> selectedModifierIds, CurrentUser user) {
        CurrentUser requiredUser = Objects.requireNonNull(user, "user is required");
        MenuItem item = loadItem(menuItemId);
        if (!item.getIkalCompanyId().equals(requiredUser.ikalCompanyId()) && !requiredUser.isCeo()) {
            throw new IllegalArgumentException("Menu item not found");
        }
        permissionService.require(
                requiredUser, MENU_READ, RequiredScope.brand(item.getBrandId()));

        List<UUID> selections = selectedModifierIds == null
                ? List.of()
                : new ArrayList<>(selectedModifierIds);
        rejectNullOrDuplicateSelections(selections);
        Map<UUID, ModifierGroup> activeGroups = loadActiveGroups(item);
        Map<UUID, Integer> countsByGroup = new HashMap<>();
        List<ValidatedModifier> validated = new ArrayList<>();
        BigDecimal totalDelta = BigDecimal.ZERO;

        for (UUID modifierId : selections) {
            Modifier modifier = modifierRepository.findAccessibleById(modifierId)
                    .orElseThrow(() -> invalidSelection());
            ModifierGroup group = activeGroups.get(modifier.getModifierGroupId());
            if (modifier.getStatus() != ModifierStatus.ACTIVE || group == null) {
                throw invalidSelection();
            }
            countsByGroup.merge(group.getId(), 1, Integer::sum);
            validated.add(new ValidatedModifier(
                    modifier.getId(), group.getId(), modifier.getNameEn(), modifier.getNameAr(),
                    modifier.getPriceDelta()));
            totalDelta = totalDelta.add(modifier.getPriceDelta());
        }

        for (ModifierGroup group : activeGroups.values()) {
            int count = countsByGroup.getOrDefault(group.getId(), 0);
            if (count < group.getMinSelections()) {
                throw new IllegalArgumentException("Modifier group minimum selections not met");
            }
            if (count > group.getMaxSelections()) {
                throw new IllegalArgumentException("Modifier group maximum selections exceeded");
            }
        }
        return new ModifierValidationResult(validated, totalDelta);
    }

    private Map<UUID, ModifierGroup> loadActiveGroups(MenuItem item) {
        Map<UUID, ModifierGroup> activeGroups = new LinkedHashMap<>();
        for (MenuItemModifierGroup link : itemGroupRepository.findAccessibleByMenuItemId(item.getId())) {
            ModifierGroup group = groupRepository.findAccessibleById(link.getModifierGroupId())
                    .orElseThrow(() -> new IllegalStateException("Attached modifier group not found"));
            if (!group.getBrandId().equals(item.getBrandId())) {
                throw new IllegalStateException("Attached modifier group belongs to another brand");
            }
            if (group.getStatus() == ModifierGroupStatus.ACTIVE) {
                activeGroups.put(group.getId(), group);
            }
        }
        return activeGroups;
    }

    private MenuItem loadItem(UUID id) {
        Objects.requireNonNull(id, "menuItemId is required");
        return itemRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
    }

    private static void rejectNullOrDuplicateSelections(List<UUID> selections) {
        Set<UUID> unique = new HashSet<>();
        for (UUID id : selections) {
            if (id == null || !unique.add(id)) {
                throw new IllegalArgumentException("Modifier selections contain null or duplicate values");
            }
        }
    }

    private static IllegalArgumentException invalidSelection() {
        return new IllegalArgumentException("Selected modifier is unavailable for this menu item");
    }
}
