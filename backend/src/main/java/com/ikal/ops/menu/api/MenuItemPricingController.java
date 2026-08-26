package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.menu.dto.CreateMenuItemPriceRequest;
import com.ikal.ops.menu.dto.MenuItemPriceResponse;
import com.ikal.ops.menu.dto.MenuItemPriceContextResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemPriceRequest;
import com.ikal.ops.menu.dto.DeactivateMenuItemPriceRequest;
import com.ikal.ops.menu.service.MenuItemPricingService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/menu/items")
public class MenuItemPricingController {
    private final MenuItemPricingService pricingService;

    public MenuItemPricingController(MenuItemPricingService pricingService) {
        this.pricingService = Objects.requireNonNull(pricingService, "pricingService is required");
    }

    @PostMapping("/{id}/prices")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.price.manage')")
    public ApiResponse<MenuItemPriceResponse> createPrice(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody CreateMenuItemPriceRequest request) {
        return ApiResponse.success(pricingService.createPrice(request.toCommand(id), currentUser));
    }

    @GetMapping("/{id}/prices")
    @PreAuthorize("hasAuthority('menu.price.manage')")
    public ApiResponse<List<MenuItemPriceResponse>> listPrices(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(pricingService.listPrices(id, currentUser));
    }

    @GetMapping("/{id}/prices/history")
    @PreAuthorize("hasAuthority('menu.price.manage')")
    public ApiResponse<List<MenuItemPriceResponse>> listPriceHistory(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(pricingService.listPriceHistory(id, currentUser));
    }

    @GetMapping("/{id}/prices/context")
    @PreAuthorize("hasAuthority('menu.price.manage')")
    public ApiResponse<MenuItemPriceContextResponse> getPriceContext(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(pricingService.getPriceContext(id, currentUser));
    }

    @GetMapping("/{id}/prices/effective")
    @PreAuthorize("hasAuthority('menu.price.manage')")
    public ApiResponse<MenuItemPriceResponse> effectivePrice(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) UUID salesChannelId,
            @RequestParam LocalDate effectiveDate,
            CurrentUser currentUser) {
        return ApiResponse.success(pricingService.resolveEffectivePrice(
                id, outletId, salesChannelId, effectiveDate, currentUser));
    }

    @GetMapping("/prices/{priceId}")
    @PreAuthorize("hasAuthority('menu.price.manage')")
    public ApiResponse<MenuItemPriceResponse> getPrice(
            @PathVariable UUID priceId, CurrentUser currentUser) {
        return ApiResponse.success(pricingService.getPrice(priceId, currentUser));
    }

    @PatchMapping("/prices/{priceId}")
    @PreAuthorize("hasAuthority('menu.price.manage')")
    public ApiResponse<MenuItemPriceResponse> updatePrice(
            @PathVariable UUID priceId,
            @Valid @RequestBody UpdateMenuItemPriceRequest request,
            CurrentUser currentUser) {
        return ApiResponse.success(pricingService.updatePrice(
                priceId, request.toCommand(), currentUser));
    }

    @PostMapping("/prices/{priceId}/deactivate")
    @PreAuthorize("hasAuthority('menu.price.manage')")
    public ApiResponse<MenuItemPriceResponse> deactivatePrice(
            @PathVariable UUID priceId,
            @Valid @RequestBody DeactivateMenuItemPriceRequest request,
            CurrentUser currentUser) {
        return ApiResponse.success(pricingService.deactivatePrice(
                priceId, request.reason(), request.version(), currentUser));
    }
}
