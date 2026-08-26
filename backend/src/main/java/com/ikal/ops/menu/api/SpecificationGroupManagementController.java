package com.ikal.ops.menu.api;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemSpecificationGroup;
import com.ikal.ops.menu.domain.SpecificationGroup;
import com.ikal.ops.menu.domain.SpecificationGroupOption;
import com.ikal.ops.menu.domain.SpecificationGroupStatus;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.MenuItemSpecificationGroupRepository;
import com.ikal.ops.menu.repository.SpecificationGroupOptionRepository;
import com.ikal.ops.menu.repository.SpecificationGroupRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.Operation;
import java.util.HashSet;
import java.math.BigDecimal;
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

@RestController
@RequestMapping("/api/v1/menu")
@Transactional
public class SpecificationGroupManagementController {

    private static final String READ = "menu.read";
    private static final String MANAGE = "menu.modifier.manage";

    private final SpecificationGroupRepository groups;
    private final SpecificationGroupOptionRepository options;
    private final MenuItemSpecificationGroupRepository assignments;
    private final MenuItemRepository items;
    private final BrandRepository brands;
    private final PermissionService permissions;

    public SpecificationGroupManagementController(
            SpecificationGroupRepository groups,
            SpecificationGroupOptionRepository options,
            MenuItemSpecificationGroupRepository assignments,
            MenuItemRepository items,
            BrandRepository brands,
            PermissionService permissions) {
        this.groups = groups;
        this.options = options;
        this.assignments = assignments;
        this.items = items;
        this.brands = brands;
        this.permissions = permissions;
    }

    @GetMapping("/specification-groups")
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('menu.read', 'menu.modifier.manage')")
    @Operation(operationId = "searchSpecificationGroups")
    public ApiResponse<List<SpecificationGroupResponse>> search(
            @RequestParam UUID brandId,
            @RequestParam(required = false) SpecificationGroupStatus status,
            @RequestParam(required = false) String query,
            CurrentUser user) {
        requireBrand(brandId, user, READ);
        return ApiResponse.success(groups.searchAccessible(brandId, status, textOrNull(query)).stream()
                .map(SpecificationGroupResponse::from)
                .toList());
    }

    @PostMapping("/specification-groups")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "createSpecificationGroup")
    public ApiResponse<SpecificationGroupResponse> create(
            @Valid @RequestBody GroupRequest request, CurrentUser user) {
        requireBrand(request.brandId(), user, MANAGE);
        SpecificationGroup group = new SpecificationGroup(
                request.brandId(),
                request.nameEn(),
                request.nameAr(),
                request.required(),
                request.minSelections(),
                request.maxSelections());
        group.markCreated(user.userId());
        return ApiResponse.success(SpecificationGroupResponse.from(groups.save(group)));
    }

    @PatchMapping("/specification-groups/{id}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "updateSpecificationGroup")
    public ApiResponse<SpecificationGroupResponse> update(
            @PathVariable UUID id, @Valid @RequestBody GroupUpdateRequest request, CurrentUser user) {
        SpecificationGroup group = group(id);
        requireBrand(group.getBrandId(), user, MANAGE);
        requireVersion(group.getVersion(), request.version());
        group.rename(request.nameEn(), request.nameAr());
        group.updateSelectionRules(request.required(), request.minSelections(), request.maxSelections());
        group.markUpdated(user.userId());
        return ApiResponse.success(SpecificationGroupResponse.from(groups.save(group)));
    }

    @GetMapping("/specification-groups/{id}")
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('menu.read', 'menu.modifier.manage')")
    @Operation(operationId = "getSpecificationGroup")
    public ApiResponse<SpecificationGroupResponse> detail(@PathVariable UUID id, CurrentUser user) {
        SpecificationGroup group = group(id);
        requireBrand(group.getBrandId(), user, READ);
        return ApiResponse.success(SpecificationGroupResponse.from(group));
    }

    @PostMapping("/specification-groups/{id}/{action:activate|deactivate}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "transitionSpecificationGroup")
    public ApiResponse<SpecificationGroupResponse> transition(
            @PathVariable UUID id, @PathVariable String action,
            @RequestBody(required = false) ReasonRequest request, CurrentUser user) {
        SpecificationGroup group = group(id);
        requireBrand(group.getBrandId(), user, MANAGE);
        if ("activate".equals(action)) {
            long activeOptions = options.findAccessibleByGroupId(id).stream()
                    .filter(option -> option.getStatus() == SpecificationGroupStatus.ACTIVE)
                    .count();
            if (activeOptions < group.getMinSelections()) {
                throw new IllegalStateException("Active options do not satisfy the group minimum");
            }
            group.activate();
        } else {
            requireReason(request);
            group.deactivate();
        }
        group.markUpdated(user.userId());
        return ApiResponse.success(SpecificationGroupResponse.from(groups.save(group)));
    }

    @DeleteMapping("/specification-groups/{id}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "deleteSpecificationGroup")
    public ApiResponse<Void> deleteGroup(
            @PathVariable UUID id, @RequestParam Long version, CurrentUser user) {
        SpecificationGroup group = group(id);
        requireBrand(group.getBrandId(), user, MANAGE);
        requireVersion(group.getVersion(), version);
        group.markDeleted(user.userId());
        groups.save(group);
        return ApiResponse.success(null);
    }

    @GetMapping("/specification-groups/{id}/options")
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('menu.read', 'menu.modifier.manage')")
    @Operation(operationId = "listSpecificationGroupOptions")
    public ApiResponse<List<SpecificationOptionResponse>> listOptions(
            @PathVariable UUID id, CurrentUser user) {
        SpecificationGroup group = group(id);
        requireBrand(group.getBrandId(), user, READ);
        return ApiResponse.success(options.findAccessibleByGroupId(id).stream()
                .map(SpecificationOptionResponse::from).toList());
    }

    @PostMapping("/specification-groups/{id}/options")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "createSpecificationGroupOption")
    public ApiResponse<SpecificationOptionResponse> createOption(
            @PathVariable UUID id, @Valid @RequestBody OptionRequest request, CurrentUser user) {
        SpecificationGroup group = group(id);
        requireBrand(group.getBrandId(), user, MANAGE);
        if (request.defaultOption()) {
            options.findAccessibleDefault(id).ifPresent(existing -> {
                existing.clearDefault();
                existing.markUpdated(user.userId());
                options.save(existing);
            });
        }
        SpecificationGroupOption option = new SpecificationGroupOption(
                id,
                request.nameEn(),
                request.nameAr(),
                request.priceDelta(),
                request.sortOrder(),
                request.defaultOption());
        option.markCreated(user.userId());
        return ApiResponse.success(SpecificationOptionResponse.from(options.save(option)));
    }

    @PatchMapping("/specification-group-options/{id}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "updateSpecificationGroupOption")
    public ApiResponse<SpecificationOptionResponse> updateOption(
            @PathVariable UUID id, @Valid @RequestBody OptionUpdateRequest request, CurrentUser user) {
        SpecificationGroupOption option = option(id);
        SpecificationGroup group = group(option.getSpecificationGroupId());
        requireBrand(group.getBrandId(), user, MANAGE);
        requireVersion(option.getVersion(), request.version());
        if (request.defaultOption()) {
            options.findAccessibleDefault(option.getSpecificationGroupId()).ifPresent(existing -> {
                if (!existing.getId().equals(option.getId())) {
                    existing.clearDefault();
                    existing.markUpdated(user.userId());
                    options.save(existing);
                }
            });
            option.markDefault();
        } else {
            option.clearDefault();
        }
        option.rename(request.nameEn(), request.nameAr());
        option.changePriceDelta(request.priceDelta());
        option.changeSortOrder(request.sortOrder());
        option.markUpdated(user.userId());
        return ApiResponse.success(SpecificationOptionResponse.from(options.save(option)));
    }

    @PostMapping("/specification-group-options/{id}/{action:activate|deactivate}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "transitionSpecificationGroupOption")
    public ApiResponse<SpecificationOptionResponse> transitionOption(
            @PathVariable UUID id, @PathVariable String action,
            @RequestBody(required = false) ReasonRequest request, CurrentUser user) {
        SpecificationGroupOption option = option(id);
        SpecificationGroup group = group(option.getSpecificationGroupId());
        requireBrand(group.getBrandId(), user, MANAGE);
        if ("activate".equals(action)) {
            option.activate();
        } else {
            requireReason(request);
            option.deactivate();
            option.clearDefault();
        }
        option.markUpdated(user.userId());
        return ApiResponse.success(SpecificationOptionResponse.from(options.save(option)));
    }

    @PostMapping("/specification-groups/{id}/options/reorder")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "reorderSpecificationGroupOptions")
    public ApiResponse<List<SpecificationOptionResponse>> reorderOptions(
            @PathVariable UUID id, @Valid @RequestBody ReorderRequest request, CurrentUser user) {
        SpecificationGroup group = group(id);
        requireBrand(group.getBrandId(), user, MANAGE);
        HashSet<UUID> seenIds = new HashSet<>();
        HashSet<Integer> seenOrders = new HashSet<>();
        List<SpecificationGroupOption> reordered = request.entries().stream().map(entry -> {
            if (!seenIds.add(entry.id()) || !seenOrders.add(entry.sortOrder())) {
                throw new IllegalArgumentException("Option ids and sort orders must be unique");
            }
            SpecificationGroupOption option = option(entry.id());
            if (!id.equals(option.getSpecificationGroupId())) {
                throw NotFoundOrAccessDeniedException.forResource("specification_option");
            }
            requireVersion(option.getVersion(), entry.version());
            option.changeSortOrder(entry.sortOrder());
            option.markUpdated(user.userId());
            return option;
        }).toList();
        return ApiResponse.success(options.saveAll(reordered).stream()
                .map(SpecificationOptionResponse::from).toList());
    }

    @DeleteMapping("/specification-group-options/{id}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "deleteSpecificationGroupOption")
    public ApiResponse<Void> deleteOption(
            @PathVariable UUID id, @RequestParam Long version, CurrentUser user) {
        SpecificationGroupOption option = option(id);
        SpecificationGroup group = group(option.getSpecificationGroupId());
        requireBrand(group.getBrandId(), user, MANAGE);
        requireVersion(option.getVersion(), version);
        option.markDeleted(user.userId());
        options.save(option);
        return ApiResponse.success(null);
    }

    @GetMapping("/items/{itemId}/specification-groups")
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('menu.read', 'menu.modifier.manage')")
    @Operation(operationId = "listItemSpecificationGroupAssignments")
    public ApiResponse<List<AssignmentResponse>> assignments(
            @PathVariable UUID itemId, CurrentUser user) {
        requireItem(itemId, user, READ);
        return ApiResponse.success(assignments.findAccessibleByMenuItemId(itemId).stream()
                .map(AssignmentResponse::from).toList());
    }

    @PostMapping("/items/{itemId}/specification-groups/{groupId}")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "assignSpecificationGroupToItem")
    public ApiResponse<AssignmentResponse> assign(
            @PathVariable UUID itemId, @PathVariable UUID groupId,
            @Valid @RequestBody(required = false) AssignmentRequest request, CurrentUser user) {
        MenuItem item = requireItem(itemId, user, MANAGE);
        SpecificationGroup group = group(groupId);
        if (!item.getBrandId().equals(group.getBrandId())) {
            throw NotFoundOrAccessDeniedException.forResource("specification_group");
        }
        MenuItemSpecificationGroup assignment = assignments
                .findAnyByMenuItemIdAndGroupId(itemId, groupId)
                .orElseGet(() -> new MenuItemSpecificationGroup(
                        itemId, groupId, request == null ? 0 : request.sortOrder()));
        if (request != null) {
            assignment.changeSortOrder(request.sortOrder());
        }
        if (assignment.getId() == null) {
            assignment.markCreated(user.userId());
        } else if (assignment.isDeleted()) {
            assignment.restore(user.userId());
        } else {
            assignment.markUpdated(user.userId());
        }
        return ApiResponse.success(AssignmentResponse.from(assignments.save(assignment)));
    }

    @DeleteMapping("/items/{itemId}/specification-groups/{groupId}")
    @PreAuthorize("hasAuthority('menu.modifier.manage')")
    @Operation(operationId = "unassignSpecificationGroupFromItem")
    public ApiResponse<Void> unassign(@PathVariable UUID itemId, @PathVariable UUID groupId, CurrentUser user) {
        requireItem(itemId, user, MANAGE);
        MenuItemSpecificationGroup assignment = assignments
                .findAccessibleByMenuItemIdAndGroupId(itemId, groupId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("specification_assignment"));
        assignment.markDeleted(user.userId());
        assignments.save(assignment);
        return ApiResponse.success(null);
    }

    private Brand requireBrand(UUID brandId, CurrentUser user, String permission) {
        Brand brand = brands.findAccessibleById(Objects.requireNonNull(brandId))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        if (!brand.belongsToIkalCompany(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("brand");
        }
        if (!permissions.hasPermission(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()))) {
            permissions.require(user, permission, RequiredScope.brand(brandId));
        }
        return brand;
    }

    private MenuItem requireItem(UUID id, CurrentUser user, String permission) {
        MenuItem item = items.findAccessibleById(Objects.requireNonNull(id))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("menu_item"));
        requireBrand(item.getBrandId(), user, permission);
        return item;
    }

    private SpecificationGroup group(UUID id) {
        return groups.findAccessibleById(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("specification_group"));
    }

    private SpecificationGroupOption option(UUID id) {
        return options.findAccessibleById(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("specification_option"));
    }

    private static String textOrNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static void requireVersion(Long actual, Long expected) {
        if (expected != null && !Objects.equals(actual, expected)) {
            throw new OptimisticLockException("Resource version is stale");
        }
    }

    private static String requireReason(ReasonRequest request) {
        if (request == null || !StringUtils.hasText(request.reason())) {
            throw new IllegalArgumentException("reason is required");
        }
        return request.reason().trim();
    }

    public record GroupRequest(
            @NotNull UUID brandId,
            @NotBlank @Size(max = 255) String nameEn,
            @NotBlank @Size(max = 255) String nameAr,
            boolean required,
            @NotNull @PositiveOrZero Integer minSelections,
            @NotNull @PositiveOrZero Integer maxSelections) {}

    public record GroupUpdateRequest(
            @NotBlank @Size(max = 255) String nameEn,
            @NotBlank @Size(max = 255) String nameAr,
            boolean required,
            @NotNull @PositiveOrZero Integer minSelections,
            @NotNull @PositiveOrZero Integer maxSelections,
            @NotNull Long version) {}

    public record OptionRequest(
            @NotBlank @Size(max = 255) String nameEn,
            @NotBlank @Size(max = 255) String nameAr,
            @NotNull @Digits(integer = 15, fraction = 4) BigDecimal priceDelta,
            @NotNull @PositiveOrZero Integer sortOrder,
            boolean defaultOption) {}

    public record OptionUpdateRequest(
            @NotBlank @Size(max = 255) String nameEn,
            @NotBlank @Size(max = 255) String nameAr,
            @NotNull @Digits(integer = 15, fraction = 4) BigDecimal priceDelta,
            @NotNull @PositiveOrZero Integer sortOrder,
            boolean defaultOption,
            @NotNull Long version) {}

    public record ReasonRequest(@NotBlank @Size(max = 500) String reason) {}

    public record ReorderEntry(
            @NotNull UUID id,
            @NotNull @PositiveOrZero Integer sortOrder,
            @NotNull Long version) {}

    public record ReorderRequest(@NotNull @Size(min = 1) List<@Valid ReorderEntry> entries) {}

    public record AssignmentRequest(@NotNull @PositiveOrZero Integer sortOrder) {}

    public record SpecificationGroupResponse(
            UUID id,
            UUID brandId,
            String nameEn,
            String nameAr,
            boolean required,
            int minSelections,
            int maxSelections,
            SpecificationGroupStatus status,
            Long version) {
        static SpecificationGroupResponse from(SpecificationGroup group) {
            return new SpecificationGroupResponse(
                    group.getId(),
                    group.getBrandId(),
                    group.getNameEn(),
                    group.getNameAr(),
                    group.isRequired(),
                    group.getMinSelections(),
                    group.getMaxSelections(),
                    group.getStatus(),
                    group.getVersion());
        }
    }

    public record SpecificationOptionResponse(
            UUID id,
            UUID specificationGroupId,
            String nameEn,
            String nameAr,
            BigDecimal priceDelta,
            int sortOrder,
            boolean defaultOption,
            SpecificationGroupStatus status,
            Long version) {
        static SpecificationOptionResponse from(SpecificationGroupOption option) {
            return new SpecificationOptionResponse(
                    option.getId(),
                    option.getSpecificationGroupId(),
                    option.getNameEn(),
                    option.getNameAr(),
                    option.getPriceDelta(),
                    option.getSortOrder(),
                    option.isDefaultOption(),
                    option.getStatus(),
                    option.getVersion());
        }
    }

    public record AssignmentResponse(UUID id, UUID menuItemId, UUID specificationGroupId, int sortOrder, Long version) {
        static AssignmentResponse from(MenuItemSpecificationGroup assignment) {
            return new AssignmentResponse(
                    assignment.getId(),
                    assignment.getMenuItemId(),
                    assignment.getSpecificationGroupId(),
                    assignment.getSortOrder(),
                    assignment.getVersion());
        }
    }
}
