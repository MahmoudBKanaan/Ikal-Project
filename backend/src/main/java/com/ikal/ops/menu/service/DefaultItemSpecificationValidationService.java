package com.ikal.ops.menu.service;

import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.ItemSpecificationOption;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemSpecificationGroup;
import com.ikal.ops.menu.domain.SpecificationGroup;
import com.ikal.ops.menu.domain.SpecificationGroupOption;
import com.ikal.ops.menu.domain.SpecificationGroupStatus;
import com.ikal.ops.menu.dto.ItemSpecificationValidationResult;
import com.ikal.ops.menu.dto.ValidatedSpecificationOption;
import com.ikal.ops.menu.repository.ItemSpecificationOptionRepository;
import com.ikal.ops.menu.repository.ItemSpecificationRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.MenuItemSpecificationGroupRepository;
import com.ikal.ops.menu.repository.SpecificationGroupOptionRepository;
import com.ikal.ops.menu.repository.SpecificationGroupRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.math.BigDecimal;
import java.util.ArrayList;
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
public class DefaultItemSpecificationValidationService
        implements ItemSpecificationValidationService {
    private static final String MENU_READ = "menu.read";

    private final MenuItemRepository itemRepository;
    private final ItemSpecificationRepository specificationRepository;
    private final ItemSpecificationOptionRepository optionRepository;
    private final MenuItemSpecificationGroupRepository groupAssignmentRepository;
    private final SpecificationGroupRepository groupRepository;
    private final SpecificationGroupOptionRepository groupOptionRepository;
    private final PermissionService permissionService;

    public DefaultItemSpecificationValidationService(
            MenuItemRepository itemRepository,
            ItemSpecificationRepository specificationRepository,
            ItemSpecificationOptionRepository optionRepository,
            MenuItemSpecificationGroupRepository groupAssignmentRepository,
            SpecificationGroupRepository groupRepository,
            SpecificationGroupOptionRepository groupOptionRepository,
            PermissionService permissionService) {
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.specificationRepository = Objects.requireNonNull(
                specificationRepository, "specificationRepository is required");
        this.optionRepository = Objects.requireNonNull(optionRepository, "optionRepository is required");
        this.groupAssignmentRepository = Objects.requireNonNull(
                groupAssignmentRepository, "groupAssignmentRepository is required");
        this.groupRepository = Objects.requireNonNull(groupRepository, "groupRepository is required");
        this.groupOptionRepository = Objects.requireNonNull(
                groupOptionRepository, "groupOptionRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
    }

    @Override
    @Transactional(readOnly = true)
    public ItemSpecificationValidationResult validateSelections(
            UUID menuItemId, List<UUID> selectedOptionIds, CurrentUser user) {
        CurrentUser requiredUser = Objects.requireNonNull(user, "user is required");
        MenuItem item = loadItem(menuItemId);
        if (!item.getIkalCompanyId().equals(requiredUser.ikalCompanyId()) && !requiredUser.isCeo()) {
            throw new IllegalArgumentException("Menu item not found");
        }
        permissionService.require(
                requiredUser, MENU_READ, RequiredScope.brand(item.getBrandId()));

        List<UUID> selections = selectedOptionIds == null
                ? List.of()
                : new ArrayList<>(selectedOptionIds);
        rejectNullOrDuplicateOptions(selections);
        Map<UUID, ItemSpecification> specifications = loadSpecifications(item.getId());
        Map<UUID, SpecificationGroup> reusableGroups = loadReusableGroups(item);
        Set<UUID> selectedSpecifications = new HashSet<>();
        Map<UUID, Integer> reusableSelectionCounts = new LinkedHashMap<>();
        List<ValidatedSpecificationOption> validated = new ArrayList<>();
        BigDecimal totalDelta = BigDecimal.ZERO;

        for (UUID optionId : selections) {
            ItemSpecificationOption option = optionRepository.findAccessibleById(optionId).orElse(null);
            if (option != null) {
                ItemSpecification specification = specifications.get(option.getSpecificationId());
                if (specification == null) throw invalidSelection();
                if (!selectedSpecifications.add(specification.getId())) {
                    throw new IllegalArgumentException(
                            "Only one option may be selected per item specification");
                }
                validated.add(new ValidatedSpecificationOption(
                        specification.getId(), specification.getType(), specification.getNameEn(),
                        specification.getNameAr(), option.getId(), option.getNameEn(), option.getNameAr(),
                        option.getPriceDelta()));
                totalDelta = totalDelta.add(option.getPriceDelta());
                continue;
            }
            SpecificationGroupOption reusableOption = groupOptionRepository.findAccessibleById(optionId)
                    .filter(candidate -> candidate.getStatus() == SpecificationGroupStatus.ACTIVE)
                    .orElseThrow(() -> invalidSelection());
            SpecificationGroup group = reusableGroups.get(reusableOption.getSpecificationGroupId());
            if (group == null) throw invalidSelection();
            int count = reusableSelectionCounts.merge(group.getId(), 1, Integer::sum);
            if (count > group.getMaxSelections()) {
                throw new IllegalArgumentException("Specification group maximum selections exceeded");
            }
            validated.add(new ValidatedSpecificationOption(
                    group.getId(), null, group.getNameEn(), group.getNameAr(),
                    reusableOption.getId(), reusableOption.getNameEn(), reusableOption.getNameAr(),
                    reusableOption.getPriceDelta()));
            totalDelta = totalDelta.add(reusableOption.getPriceDelta());
        }

        boolean missingRequired = specifications.values().stream()
                .anyMatch(specification -> specification.isRequired()
                        && !selectedSpecifications.contains(specification.getId()));
        if (missingRequired) {
            throw new IllegalArgumentException("Required item specification option is missing");
        }
        boolean reusableBoundsViolated = reusableGroups.values().stream().anyMatch(group -> {
            int count = reusableSelectionCounts.getOrDefault(group.getId(), 0);
            return count < group.getMinSelections() || count > group.getMaxSelections();
        });
        if (reusableBoundsViolated) {
            throw new IllegalArgumentException("Specification group selection requirements are not met");
        }
        return new ItemSpecificationValidationResult(validated, totalDelta);
    }

    private Map<UUID, SpecificationGroup> loadReusableGroups(MenuItem item) {
        List<MenuItemSpecificationGroup> assignments =
                groupAssignmentRepository.findAccessibleByMenuItemId(item.getId());
        if (assignments.isEmpty()) return Map.of();
        Set<UUID> ids = assignments.stream()
                .map(MenuItemSpecificationGroup::getSpecificationGroupId)
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
        Map<UUID, SpecificationGroup> available = groupRepository.findAccessibleByIds(ids).stream()
                .filter(group -> group.getBrandId().equals(item.getBrandId()))
                .filter(group -> group.getStatus() == SpecificationGroupStatus.ACTIVE)
                .collect(java.util.stream.Collectors.toMap(
                        SpecificationGroup::getId, group -> group,
                        (left, right) -> left, LinkedHashMap::new));
        Map<UUID, SpecificationGroup> ordered = new LinkedHashMap<>();
        assignments.forEach(assignment -> {
            SpecificationGroup group = available.get(assignment.getSpecificationGroupId());
            if (group != null) ordered.put(group.getId(), group);
        });
        return ordered;
    }

    private Map<UUID, ItemSpecification> loadSpecifications(UUID menuItemId) {
        Map<UUID, ItemSpecification> specifications = new LinkedHashMap<>();
        for (ItemSpecification specification
                : specificationRepository.searchAccessible(menuItemId, null, null)) {
            specifications.put(specification.getId(), specification);
        }
        return specifications;
    }

    private MenuItem loadItem(UUID id) {
        Objects.requireNonNull(id, "menuItemId is required");
        return itemRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
    }

    private static void rejectNullOrDuplicateOptions(List<UUID> selections) {
        Set<UUID> unique = new HashSet<>();
        for (UUID id : selections) {
            if (id == null || !unique.add(id)) {
                throw new IllegalArgumentException(
                        "Item specification selections contain null or duplicate values");
            }
        }
    }

    private static IllegalArgumentException invalidSelection() {
        return new IllegalArgumentException(
                "Selected option is unavailable for this menu item");
    }
}
