package com.ikal.ops.menu.api;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.ItemSpecificationOption;
import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.domain.ModifierGroup;
import com.ikal.ops.menu.domain.ModifierGroupStatus;
import com.ikal.ops.menu.domain.ModifierStatus;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemModifierGroup;
import com.ikal.ops.menu.domain.SpecificationType;
import com.ikal.ops.menu.dto.ItemSpecificationOptionResponse;
import com.ikal.ops.menu.dto.ItemSpecificationResponse;
import com.ikal.ops.menu.dto.MenuItemModifierGroupResponse;
import com.ikal.ops.menu.dto.ModifierGroupResponse;
import com.ikal.ops.menu.dto.ModifierResponse;
import com.ikal.ops.menu.mapper.ItemSpecificationMapper;
import com.ikal.ops.menu.mapper.ItemSpecificationOptionMapper;
import com.ikal.ops.menu.mapper.MenuItemModifierGroupMapper;
import com.ikal.ops.menu.mapper.ModifierGroupMapper;
import com.ikal.ops.menu.mapper.ModifierMapper;
import com.ikal.ops.menu.repository.ItemSpecificationOptionRepository;
import com.ikal.ops.menu.repository.ItemSpecificationRepository;
import com.ikal.ops.menu.repository.MenuItemModifierGroupRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.ModifierGroupRepository;
import com.ikal.ops.menu.repository.ModifierRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Management CRUD for modifier groups/options, item specifications/options, and assignments. */
@RestController
@RequestMapping("/api/v1/menu")
@Transactional
public class ModifierSpecificationManagementController {
    private final ModifierGroupRepository groups;
    private final ModifierRepository modifiers;
    private final ItemSpecificationRepository specifications;
    private final ItemSpecificationOptionRepository specificationOptions;
    private final MenuItemModifierGroupRepository assignments;
    private final MenuItemRepository items;
    private final BrandRepository brands;
    private final PermissionService permissions;
    private final ModifierGroupMapper groupMapper;
    private final ModifierMapper modifierMapper;
    private final ItemSpecificationMapper specificationMapper;
    private final ItemSpecificationOptionMapper optionMapper;
    private final MenuItemModifierGroupMapper assignmentMapper;

    public ModifierSpecificationManagementController(
            ModifierGroupRepository groups, ModifierRepository modifiers,
            ItemSpecificationRepository specifications,
            ItemSpecificationOptionRepository specificationOptions,
            MenuItemModifierGroupRepository assignments, MenuItemRepository items,
            BrandRepository brands, PermissionService permissions,
            ModifierGroupMapper groupMapper, ModifierMapper modifierMapper,
            ItemSpecificationMapper specificationMapper,
            ItemSpecificationOptionMapper optionMapper,
            MenuItemModifierGroupMapper assignmentMapper) {
        this.groups = groups; this.modifiers = modifiers; this.specifications = specifications;
        this.specificationOptions = specificationOptions; this.assignments = assignments;
        this.items = items; this.brands = brands; this.permissions = permissions;
        this.groupMapper = groupMapper; this.modifierMapper = modifierMapper;
        this.specificationMapper = specificationMapper; this.optionMapper = optionMapper;
        this.assignmentMapper = assignmentMapper;
    }

    @GetMapping("/modifier-groups") @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('menu.read')")
    @Operation(operationId = "searchModifierGroups")
    public ApiResponse<List<ModifierGroupResponse>> groups(
            @RequestParam UUID brandId, @RequestParam(required = false) ModifierGroupStatus status,
            @RequestParam(required = false) String query, CurrentUser user) {
        requireBrand(brandId, user, "menu.read");
        return ApiResponse.success(groupMapper.toResponses(groups.searchAccessible(
                brandId, status, textOrNull(query))));
    }

    @GetMapping("/modifier-groups/{id}") @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('menu.read')")
    @Operation(operationId = "getModifierGroup")
    public ApiResponse<ModifierGroupResponse> group(@PathVariable UUID id, CurrentUser user) {
        ModifierGroup group = group(id); requireBrand(group.getBrandId(), user, "menu.read");
        return ApiResponse.success(groupMapper.toResponse(group));
    }

    @PostMapping("/modifier-groups") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "createModifierGroup")
    public ApiResponse<ModifierGroupResponse> createGroup(
            @Valid @RequestBody GroupRequest request, CurrentUser user) {
        requireBrand(request.brandId(), user, "menu.modifier.manage");
        List<ModifierRequest> requestedOptions = request.options() == null ? List.of() : request.options();
        if (!requestedOptions.isEmpty() && request.maxSelections() > requestedOptions.size()) {
            throw new IllegalArgumentException("maxSelections cannot exceed the number of modifier options");
        }
        ModifierGroup group = new ModifierGroup(request.brandId(), request.nameEn(), request.nameAr(),
                request.required(), request.minSelections(), request.maxSelections());
        group.markCreated(user.userId());
        ModifierGroup savedGroup = groups.save(group);
        List<Modifier> createdOptions = requestedOptions.stream().map(option -> {
            Modifier modifier = new Modifier(savedGroup.getId(), option.nameEn(), option.nameAr(), option.priceDelta());
            modifier.markCreated(user.userId());
            return modifier;
        }).toList();
        if (!createdOptions.isEmpty()) modifiers.saveAll(createdOptions);
        return ApiResponse.success(groupMapper.toResponse(savedGroup));
    }

    @PatchMapping("/modifier-groups/{id}") @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "updateModifierGroup")
    public ApiResponse<ModifierGroupResponse> updateGroup(
            @PathVariable UUID id, @Valid @RequestBody GroupUpdateRequest request, CurrentUser user) {
        ModifierGroup group = group(id); requireBrand(group.getBrandId(), user, "menu.modifier.manage");
        requireVersion(group, request.version()); group.rename(request.nameEn(), request.nameAr());
        group.updateSelectionRules(request.required(), request.minSelections(), request.maxSelections());
        group.markUpdated(user.userId()); return ApiResponse.success(groupMapper.toResponse(groups.save(group)));
    }

    @PostMapping("/modifier-groups/{id}/{action:activate|deactivate}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "transitionModifierGroup")
    public ApiResponse<ModifierGroupResponse> groupStatus(@PathVariable UUID id, @PathVariable String action,
            @RequestBody(required = false) ReasonRequest request, CurrentUser user) {
        ModifierGroup group = group(id); requireBrand(group.getBrandId(), user, "menu.modifier.manage");
        if ("activate".equals(action)) group.activate(); else group.deactivate(requireReason(request));
        group.markUpdated(user.userId()); return ApiResponse.success(groupMapper.toResponse(groups.save(group)));
    }

    @DeleteMapping("/modifier-groups/{id}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "deleteModifierGroup")
    public ApiResponse<Void> deleteGroup(@PathVariable UUID id, @RequestParam Long version, CurrentUser user) {
        ModifierGroup group = group(id); requireBrand(group.getBrandId(), user, "menu.modifier.manage");
        requireVersion(group, version); group.markDeleted(user.userId()); groups.save(group);
        return ApiResponse.success(null);
    }

    @GetMapping("/modifier-groups/{groupId}/options") @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('menu.read')")
    @Operation(operationId = "listModifierOptions")
    public ApiResponse<List<ModifierResponse>> modifiers(@PathVariable UUID groupId,
            @RequestParam(required = false) ModifierStatus status,
            @RequestParam(required = false) String query, CurrentUser user) {
        ModifierGroup group = group(groupId); requireBrand(group.getBrandId(), user, "menu.read");
        return ApiResponse.success(modifierMapper.toResponses(modifiers.searchAccessible(groupId, status, textOrNull(query))));
    }

    @PostMapping("/modifier-groups/{groupId}/options") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "createModifierOption")
    public ApiResponse<ModifierResponse> createModifier(@PathVariable UUID groupId,
            @Valid @RequestBody ModifierRequest request, CurrentUser user) {
        ModifierGroup group = group(groupId); requireBrand(group.getBrandId(), user, "menu.modifier.manage");
        Modifier modifier = new Modifier(groupId, request.nameEn(), request.nameAr(), request.priceDelta());
        modifier.markCreated(user.userId()); return ApiResponse.success(modifierMapper.toResponse(modifiers.save(modifier)));
    }

    @PatchMapping("/modifier-options/{id}") @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "updateModifierOption")
    public ApiResponse<ModifierResponse> updateModifier(@PathVariable UUID id,
            @Valid @RequestBody ModifierUpdateRequest request, CurrentUser user) {
        Modifier modifier = modifier(id); ModifierGroup group = group(modifier.getModifierGroupId());
        requireBrand(group.getBrandId(), user, "menu.modifier.manage"); requireVersion(modifier, request.version());
        modifier.rename(request.nameEn(), request.nameAr()); modifier.changePriceDelta(request.priceDelta());
        modifier.markUpdated(user.userId()); return ApiResponse.success(modifierMapper.toResponse(modifiers.save(modifier)));
    }

    @PostMapping("/modifier-options/{id}/{action:activate|deactivate}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "transitionModifierOption")
    public ApiResponse<ModifierResponse> modifierStatus(@PathVariable UUID id, @PathVariable String action,
            @RequestBody(required = false) ReasonRequest request, CurrentUser user) {
        Modifier modifier = modifier(id); ModifierGroup group = group(modifier.getModifierGroupId());
        requireBrand(group.getBrandId(), user, "menu.modifier.manage");
        if ("activate".equals(action)) modifier.activate(); else modifier.deactivate(requireReason(request));
        modifier.markUpdated(user.userId()); return ApiResponse.success(modifierMapper.toResponse(modifiers.save(modifier)));
    }

    @DeleteMapping("/modifier-options/{id}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "deleteModifierOption")
    public ApiResponse<Void> deleteModifier(@PathVariable UUID id, @RequestParam Long version, CurrentUser user) {
        Modifier modifier = modifier(id); requireBrand(group(modifier.getModifierGroupId()).getBrandId(), user, "menu.modifier.manage");
        requireVersion(modifier, version); modifier.markDeleted(user.userId()); modifiers.save(modifier);
        return ApiResponse.success(null);
    }

    @GetMapping("/items/{itemId}/specifications") @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<List<ItemSpecificationResponse>> specifications(@PathVariable UUID itemId,
            @RequestParam(required = false) SpecificationType type,
            @RequestParam(required = false) String query, CurrentUser user) {
        requireItem(itemId, user, "menu.read");
        return ApiResponse.success(specificationMapper.toResponses(specifications.searchAccessible(itemId, type, textOrNull(query))));
    }

    @PostMapping("/items/{itemId}/specifications") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    public ApiResponse<ItemSpecificationResponse> createSpecification(@PathVariable UUID itemId,
            @Valid @RequestBody SpecificationRequest request, CurrentUser user) {
        requireItem(itemId, user, "menu.modifier.manage"); ItemSpecification specification = new ItemSpecification(
                itemId, request.nameEn(), request.nameAr(), request.type(), request.required());
        specification.markCreated(user.userId());
        return ApiResponse.success(specificationMapper.toResponse(specifications.save(specification)));
    }

    @GetMapping("/specifications/{id}") @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<ItemSpecificationResponse> specification(@PathVariable UUID id, CurrentUser user) {
        ItemSpecification specification = specification(id); requireItem(specification.getMenuItemId(), user, "menu.read");
        return ApiResponse.success(specificationMapper.toResponse(specification));
    }

    @PatchMapping("/specifications/{id}") @PreAuthorize("hasAuthority('menu.modifier.manage')")
    public ApiResponse<ItemSpecificationResponse> updateSpecification(@PathVariable UUID id,
            @Valid @RequestBody SpecificationUpdateRequest request, CurrentUser user) {
        ItemSpecification specification = specification(id); requireItem(specification.getMenuItemId(), user, "menu.modifier.manage");
        requireVersion(specification, request.version()); specification.rename(request.nameEn(), request.nameAr());
        specification.changeType(request.type()); specification.changeRequired(request.required());
        specification.markUpdated(user.userId()); return ApiResponse.success(specificationMapper.toResponse(specifications.save(specification)));
    }

    @DeleteMapping("/specifications/{id}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    public ApiResponse<Void> deleteSpecification(@PathVariable UUID id, @RequestParam Long version, CurrentUser user) {
        ItemSpecification specification = specification(id); requireItem(specification.getMenuItemId(), user, "menu.modifier.manage");
        requireVersion(specification, version); specification.markDeleted(user.userId()); specifications.save(specification);
        return ApiResponse.success(null);
    }

    @GetMapping("/specifications/{id}/options") @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<List<ItemSpecificationOptionResponse>> specificationOptions(@PathVariable UUID id, CurrentUser user) {
        ItemSpecification specification = specification(id); requireItem(specification.getMenuItemId(), user, "menu.read");
        return ApiResponse.success(optionMapper.toResponses(specificationOptions.searchAccessible(id, null)));
    }

    @PostMapping("/specifications/{id}/options") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    public ApiResponse<ItemSpecificationOptionResponse> createSpecificationOption(@PathVariable UUID id,
            @Valid @RequestBody SpecificationOptionRequest request, CurrentUser user) {
        ItemSpecification specification = specification(id); requireItem(specification.getMenuItemId(), user, "menu.modifier.manage");
        clearExistingDefault(id, request.defaultOption(), user);
        ItemSpecificationOption option = new ItemSpecificationOption(id, request.nameEn(), request.nameAr(),
                request.priceDelta(), request.sortOrder(), request.defaultOption());
        option.markCreated(user.userId()); return ApiResponse.success(optionMapper.toResponse(specificationOptions.save(option)));
    }

    @PatchMapping("/specification-options/{id}") @PreAuthorize("hasAuthority('menu.modifier.manage')")
    public ApiResponse<ItemSpecificationOptionResponse> updateSpecificationOption(@PathVariable UUID id,
            @Valid @RequestBody SpecificationOptionUpdateRequest request, CurrentUser user) {
        ItemSpecificationOption option = specificationOption(id); ItemSpecification specification = specification(option.getSpecificationId());
        requireItem(specification.getMenuItemId(), user, "menu.modifier.manage"); requireVersion(option, request.version());
        clearExistingDefault(option.getSpecificationId(), request.defaultOption(), user);
        option.rename(request.nameEn(), request.nameAr()); option.changePriceDelta(request.priceDelta());
        option.changeSortOrder(request.sortOrder()); if (request.defaultOption()) option.markDefault(); else option.clearDefault();
        option.markUpdated(user.userId()); return ApiResponse.success(optionMapper.toResponse(specificationOptions.save(option)));
    }

    @PostMapping("/specifications/{id}/options/reorder") @PreAuthorize("hasAuthority('menu.modifier.manage')")
    public ApiResponse<List<ItemSpecificationOptionResponse>> reorderSpecificationOptions(@PathVariable UUID id,
            @Valid @RequestBody ReorderRequest request, CurrentUser user) {
        ItemSpecification specification = specification(id); requireItem(specification.getMenuItemId(), user, "menu.modifier.manage");
        HashSet<UUID> seen = new HashSet<>(); List<ItemSpecificationOption> reordered = request.entries().stream().map(entry -> {
            if (!seen.add(entry.id())) throw new IllegalArgumentException("Duplicate option id");
            ItemSpecificationOption option = specificationOption(entry.id());
            if (!id.equals(option.getSpecificationId())) throw NotFoundOrAccessDeniedException.forResource("specification_option");
            requireVersion(option, entry.version()); option.changeSortOrder(entry.sortOrder()); option.markUpdated(user.userId()); return option;
        }).toList();
        return ApiResponse.success(optionMapper.toResponses(specificationOptions.saveAll(reordered)));
    }

    @DeleteMapping("/specification-options/{id}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    public ApiResponse<Void> deleteSpecificationOption(@PathVariable UUID id, @RequestParam Long version, CurrentUser user) {
        ItemSpecificationOption option = specificationOption(id); requireItem(specification(option.getSpecificationId()).getMenuItemId(), user, "menu.modifier.manage");
        requireVersion(option, version); option.markDeleted(user.userId()); specificationOptions.save(option);
        return ApiResponse.success(null);
    }

    @GetMapping("/items/{itemId}/modifier-groups") @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('menu.read')")
    @Operation(operationId = "listItemModifierGroupAssignments")
    public ApiResponse<List<MenuItemModifierGroupResponse>> assignments(@PathVariable UUID itemId, CurrentUser user) {
        requireItem(itemId, user, "menu.read"); return ApiResponse.success(assignmentMapper.toResponses(assignments.findAccessibleByMenuItemId(itemId)));
    }

    @PostMapping("/items/{itemId}/modifier-groups") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "assignModifierGroupToItem")
    public ApiResponse<MenuItemModifierGroupResponse> assign(@PathVariable UUID itemId,
            @Valid @RequestBody AssignmentRequest request, CurrentUser user) {
        MenuItem item = requireItem(itemId, user, "menu.modifier.manage"); ModifierGroup group = group(request.modifierGroupId());
        if (!item.getBrandId().equals(group.getBrandId())) throw NotFoundOrAccessDeniedException.forResource("modifier_group");
        MenuItemModifierGroup link = assignments.findAnyByMenuItemIdAndModifierGroupId(itemId, request.modifierGroupId())
                .orElseGet(() -> new MenuItemModifierGroup(itemId, request.modifierGroupId(), request.sortOrder()));
        link.changeSortOrder(request.sortOrder());
        if (link.getId() == null) link.markCreated(user.userId());
        else if (link.isDeleted()) link.restore(user.userId());
        else link.markUpdated(user.userId());
        return ApiResponse.success(assignmentMapper.toResponse(assignments.save(link)));
    }

    @DeleteMapping("/items/{itemId}/modifier-groups/{groupId}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "unassignModifierGroupFromItem")
    public ApiResponse<Void> unassign(@PathVariable UUID itemId, @PathVariable UUID groupId, CurrentUser user) {
        requireItem(itemId, user, "menu.modifier.manage"); MenuItemModifierGroup link = assignments
                .findAccessibleByMenuItemIdAndModifierGroupId(itemId, groupId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("modifier_assignment"));
        link.markDeleted(user.userId()); assignments.save(link);
        return ApiResponse.success(null);
    }

    private Brand requireBrand(UUID brandId, CurrentUser user, String permission) {
        Brand brand = brands.findAccessibleById(Objects.requireNonNull(brandId))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        if (!brand.belongsToIkalCompany(user.ikalCompanyId())) throw NotFoundOrAccessDeniedException.forResource("brand");
        if (!permissions.hasPermission(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId())))
            permissions.require(user, permission, RequiredScope.brand(brandId));
        return brand;
    }

    private MenuItem requireItem(UUID id, CurrentUser user, String permission) {
        MenuItem item = items.findAccessibleById(Objects.requireNonNull(id))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu_item"));
        if (!item.getIkalCompanyId().equals(user.ikalCompanyId())) throw NotFoundOrAccessDeniedException.forResource("menu_item");
        requireBrand(item.getBrandId(), user, permission); return item;
    }
    private ModifierGroup group(UUID id) { return groups.findAccessibleById(id).orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("modifier_group")); }
    private Modifier modifier(UUID id) { return modifiers.findAccessibleById(id).orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("modifier")); }
    private ItemSpecification specification(UUID id) { return specifications.findAccessibleById(id).orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("item_specification")); }
    private ItemSpecificationOption specificationOption(UUID id) { return specificationOptions.findAccessibleById(id).orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("specification_option")); }
    private void clearExistingDefault(UUID specificationId, boolean requested, CurrentUser user) {
        if (!requested) return; specificationOptions.findAccessibleDefault(specificationId).ifPresent(existing -> { existing.clearDefault(); existing.markUpdated(user.userId()); specificationOptions.save(existing); });
    }
    private static String textOrNull(String value) { return StringUtils.hasText(value) ? value.trim() : null; }
    private static String requireReason(ReasonRequest request) { if (request == null || !StringUtils.hasText(request.reason())) throw new IllegalArgumentException("reason is required"); return request.reason().trim(); }
    private static void requireVersion(BaseEntity entity, Long expected) { if (!Objects.equals(entity.getVersion(), expected)) throw new OptimisticLockException("Resource version is stale"); }

    public record GroupRequest(@NotNull UUID brandId, @NotBlank @Size(max=255) String nameEn,
            @NotBlank @Size(max=255) String nameAr, boolean required,
            @NotNull @PositiveOrZero Integer minSelections,
            @NotNull @PositiveOrZero Integer maxSelections,
            @Size(max=100) List<@Valid ModifierRequest> options) {}
    public record GroupUpdateRequest(@NotBlank @Size(max=255) String nameEn, @NotBlank @Size(max=255) String nameAr, boolean required, @NotNull @PositiveOrZero Integer minSelections, @NotNull @PositiveOrZero Integer maxSelections, @NotNull Long version) {}
    public record ModifierRequest(@NotBlank @Size(max=255) String nameEn, @NotBlank @Size(max=255) String nameAr, @NotNull @Digits(integer=15, fraction=4) BigDecimal priceDelta) {}
    public record ModifierUpdateRequest(@NotBlank @Size(max=255) String nameEn, @NotBlank @Size(max=255) String nameAr, @NotNull @Digits(integer=15, fraction=4) BigDecimal priceDelta, @NotNull Long version) {}
    public record SpecificationRequest(@NotBlank @Size(max=255) String nameEn, @NotBlank @Size(max=255) String nameAr, @NotNull SpecificationType type, boolean required) {}
    public record SpecificationUpdateRequest(@NotBlank @Size(max=255) String nameEn, @NotBlank @Size(max=255) String nameAr, @NotNull SpecificationType type, boolean required, @NotNull Long version) {}
    public record SpecificationOptionRequest(@NotBlank @Size(max=255) String nameEn, @NotBlank @Size(max=255) String nameAr, @NotNull @Digits(integer=15, fraction=4) BigDecimal priceDelta, @NotNull @PositiveOrZero Integer sortOrder, boolean defaultOption) {}
    public record SpecificationOptionUpdateRequest(@NotBlank @Size(max=255) String nameEn, @NotBlank @Size(max=255) String nameAr, @NotNull @Digits(integer=15, fraction=4) BigDecimal priceDelta, @NotNull @PositiveOrZero Integer sortOrder, boolean defaultOption, @NotNull Long version) {}
    public record ReorderEntry(@NotNull UUID id, @NotNull @PositiveOrZero Integer sortOrder, @NotNull Long version) {}
    public record ReorderRequest(@NotNull @Size(min=1) List<@Valid ReorderEntry> entries) {}
    public record AssignmentRequest(@NotNull UUID modifierGroupId, @NotNull @PositiveOrZero Integer sortOrder) {}
    public record ReasonRequest(@NotBlank @Size(max=500) String reason) {}
}
