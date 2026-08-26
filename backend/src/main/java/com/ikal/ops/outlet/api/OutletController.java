package com.ikal.ops.outlet.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.dto.CreateOutletRequest;
import com.ikal.ops.outlet.dto.LifecycleReasonRequest;
import com.ikal.ops.outlet.dto.OutletHoursResponse;
import com.ikal.ops.outlet.dto.OutletResponse;
import com.ikal.ops.outlet.dto.OutletSearchRequest;
import com.ikal.ops.outlet.dto.OutletServiceAreaResponse;
import com.ikal.ops.outlet.dto.OutletSummary;
import com.ikal.ops.outlet.dto.ReplaceOutletHoursRequest;
import com.ikal.ops.outlet.dto.UpdateOutletRequest;
import com.ikal.ops.outlet.dto.UpsertOutletServiceAreaRequest;
import com.ikal.ops.outlet.service.OutletService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/outlets")
public class OutletController {

    private final OutletService outletService;

    public OutletController(OutletService outletService) {
        this.outletService = Objects.requireNonNull(outletService, "outletService is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('outlet.read')")
    public ApiResponse<List<OutletSummary>> searchOutlets(
            CurrentUser currentUser,
            @RequestParam UUID ikalCompanyId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) OutletType outletType,
            @RequestParam(required = false) OutletStatus status,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String query) {
        OutletSearchRequest request =
                new OutletSearchRequest(ikalCompanyId, brandId, legalEntityId, outletType, status, city, query);
        return success(outletService.searchOutlets(request.toQuery(), currentUser));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('outlet.manage')")
    public ApiResponse<OutletResponse> createOutlet(
            CurrentUser currentUser, @Valid @RequestBody CreateOutletRequest request) {
        return success(outletService.createOutlet(request.toCommand(), currentUser));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('outlet.manage')")
    public ApiResponse<OutletResponse> updateOutlet(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody UpdateOutletRequest request) {
        return success(outletService.updateOutlet(id, request.toCommand(), currentUser));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('outlet.read')")
    public ApiResponse<OutletResponse> getOutlet(@PathVariable UUID id, CurrentUser currentUser) {
        return success(outletService.getOutlet(id, currentUser));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('outlet.manage')")
    public ApiResponse<OutletResponse> activateOutlet(@PathVariable UUID id, CurrentUser currentUser) {
        return success(outletService.activateOutlet(id, currentUser));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('outlet.manage')")
    public ApiResponse<OutletResponse> deactivateOutlet(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody LifecycleReasonRequest request) {
        return success(outletService.deactivateOutlet(id, request.reason(), currentUser));
    }

    @GetMapping("/{id}/hours")
    @PreAuthorize("hasAuthority('outlet.read')")
    public ApiResponse<OutletHoursResponse> getHours(@PathVariable UUID id, CurrentUser currentUser) {
        return success(outletService.getHours(id, currentUser));
    }

    @PutMapping("/{id}/hours")
    @PreAuthorize("hasAuthority('outlet.manage')")
    public ApiResponse<OutletHoursResponse> replaceHours(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody ReplaceOutletHoursRequest request) {
        return success(outletService.replaceHours(id, request, currentUser));
    }

    @GetMapping("/{id}/service-areas")
    @PreAuthorize("hasAuthority('outlet.read')")
    public ApiResponse<List<OutletServiceAreaResponse>> listServiceAreas(
            @PathVariable UUID id, CurrentUser currentUser) {
        return success(outletService.listServiceAreas(id, currentUser));
    }

    @PostMapping("/{id}/service-areas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('outlet.manage')")
    public ApiResponse<OutletServiceAreaResponse> createServiceArea(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody UpsertOutletServiceAreaRequest request) {
        return success(outletService.createServiceArea(id, request, currentUser));
    }

    @PatchMapping("/{id}/service-areas/{areaId}")
    @PreAuthorize("hasAuthority('outlet.manage')")
    public ApiResponse<OutletServiceAreaResponse> updateServiceArea(
            @PathVariable UUID id,
            @PathVariable UUID areaId,
            CurrentUser currentUser,
            @Valid @RequestBody UpsertOutletServiceAreaRequest request) {
        return success(outletService.updateServiceArea(id, areaId, request, currentUser));
    }

    @DeleteMapping("/{id}/service-areas/{areaId}")
    @PreAuthorize("hasAuthority('outlet.manage')")
    public ApiResponse<Void> deleteServiceArea(
            @PathVariable UUID id, @PathVariable UUID areaId, CurrentUser currentUser) {
        outletService.deleteServiceArea(id, areaId, currentUser);
        return success(null);
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
