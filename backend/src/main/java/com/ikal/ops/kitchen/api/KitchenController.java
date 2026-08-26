package com.ikal.ops.kitchen.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;
import com.ikal.ops.kitchen.dto.CreateKitchenRequest;
import com.ikal.ops.kitchen.dto.KitchenResponse;
import com.ikal.ops.kitchen.dto.KitchenSearchQuery;
import com.ikal.ops.kitchen.dto.KitchenStationResponse;
import com.ikal.ops.kitchen.dto.KitchenSummary;
import com.ikal.ops.kitchen.dto.LifecycleReasonRequest;
import com.ikal.ops.kitchen.dto.UpdateKitchenRequest;
import com.ikal.ops.kitchen.dto.UpsertKitchenStationRequest;
import com.ikal.ops.kitchen.service.KitchenService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/kitchens")
public class KitchenController {

    private final KitchenService kitchenService;

    public KitchenController(KitchenService kitchenService) {
        this.kitchenService = Objects.requireNonNull(kitchenService, "kitchenService is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('kitchen.read')")
    public ApiResponse<List<KitchenSummary>> searchKitchens(
            CurrentUser currentUser,
            @RequestParam UUID ikalCompanyId,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) KitchenType kitchenType,
            @RequestParam(required = false) KitchenStatus status,
            @RequestParam(required = false) String query) {
        KitchenSearchQuery searchQuery =
                new KitchenSearchQuery(ikalCompanyId, outletId, kitchenType, status, query);
        return success(kitchenService.searchKitchens(searchQuery, currentUser));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('kitchen.manage')")
    public ApiResponse<KitchenResponse> createKitchen(
            CurrentUser currentUser, @Valid @RequestBody CreateKitchenRequest request) {
        return success(kitchenService.createKitchen(request.toCommand(), currentUser));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('kitchen.manage')")
    public ApiResponse<KitchenResponse> updateKitchen(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody UpdateKitchenRequest request) {
        return success(kitchenService.updateKitchen(id, request.toCommand(), currentUser));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('kitchen.read')")
    public ApiResponse<KitchenResponse> getKitchen(@PathVariable UUID id, CurrentUser currentUser) {
        return success(kitchenService.getKitchen(id, currentUser));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('kitchen.manage')")
    public ApiResponse<KitchenResponse> activateKitchen(@PathVariable UUID id, CurrentUser currentUser) {
        return success(kitchenService.activateKitchen(id, currentUser));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('kitchen.manage')")
    public ApiResponse<KitchenResponse> deactivateKitchen(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody LifecycleReasonRequest request) {
        return success(kitchenService.deactivateKitchen(id, request.reason(), currentUser));
    }

    @GetMapping("/{id}/stations")
    @PreAuthorize("hasAuthority('kitchen.read')")
    public ApiResponse<List<KitchenStationResponse>> listStations(
            @PathVariable UUID id, CurrentUser currentUser) {
        return success(kitchenService.listStations(id, currentUser));
    }

    @PostMapping("/{id}/stations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('kitchen.manage')")
    public ApiResponse<KitchenStationResponse> createStation(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody UpsertKitchenStationRequest request) {
        return success(kitchenService.createStation(id, request, currentUser));
    }

    @PatchMapping("/{id}/stations/{stationId}")
    @PreAuthorize("hasAuthority('kitchen.manage')")
    public ApiResponse<KitchenStationResponse> updateStation(
            @PathVariable UUID id,
            @PathVariable UUID stationId,
            CurrentUser currentUser,
            @Valid @RequestBody UpsertKitchenStationRequest request) {
        return success(kitchenService.updateStation(id, stationId, request, currentUser));
    }

    @PostMapping("/{id}/stations/{stationId}/deactivate")
    @PreAuthorize("hasAuthority('kitchen.manage')")
    public ApiResponse<KitchenStationResponse> deactivateStation(
            @PathVariable UUID id, @PathVariable UUID stationId, CurrentUser currentUser) {
        return success(kitchenService.deactivateStation(id, stationId, currentUser));
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
