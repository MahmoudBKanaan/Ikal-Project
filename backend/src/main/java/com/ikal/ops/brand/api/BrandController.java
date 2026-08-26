package com.ikal.ops.brand.api;

import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.dto.BrandDestinationResponse;
import com.ikal.ops.brand.dto.BrandResponse;
import com.ikal.ops.brand.dto.BrandSearchRequest;
import com.ikal.ops.brand.dto.BrandSummary;
import com.ikal.ops.brand.dto.CreateBrandRequest;
import com.ikal.ops.brand.dto.DeactivateBrandRequest;
import com.ikal.ops.brand.dto.UpdateBrandRequest;
import com.ikal.ops.brand.dto.UpsertBrandDestinationRequest;
import com.ikal.ops.brand.service.BrandService;
import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/brands")
public class BrandController {

    private final BrandService brandService;

    public BrandController(BrandService brandService) {
        this.brandService = Objects.requireNonNull(brandService, "brandService is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('brand.read')")
    public ApiResponse<List<BrandSummary>> searchBrands(
            CurrentUser currentUser,
            @RequestParam UUID ikalCompanyId,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) BrandType brandType,
            @RequestParam(required = false) BrandPositioning positioning,
            @RequestParam(required = false) BrandStatus status,
            @RequestParam(required = false) String query) {
        BrandSearchRequest request = new BrandSearchRequest(
                ikalCompanyId, legalEntityId, brandType, positioning, status, query);
        return success(brandService.searchBrandSummaries(request.toQuery(), currentUser));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('brand.read')")
    public ApiResponse<BrandResponse> getBrand(@PathVariable UUID id, CurrentUser currentUser) {
        return success(brandService.getBrand(id, currentUser));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('brand.manage')")
    public ApiResponse<BrandResponse> createBrand(
            CurrentUser currentUser, @Valid @RequestBody CreateBrandRequest request) {
        return success(brandService.createBrand(request.toCommand(), currentUser));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('brand.manage')")
    public ApiResponse<BrandResponse> updateBrand(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody UpdateBrandRequest request) {
        return success(brandService.updateBrand(id, request.toCommand(), currentUser));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('brand.manage')")
    public ApiResponse<BrandResponse> activateBrand(@PathVariable UUID id, CurrentUser currentUser) {
        return success(brandService.activateBrand(id, currentUser));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('brand.manage')")
    public ApiResponse<BrandResponse> deactivateBrand(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody DeactivateBrandRequest request) {
        return success(brandService.deactivateBrand(id, request.reason(), currentUser));
    }

    @GetMapping("/{id}/destinations")
    @PreAuthorize("hasAuthority('brand.read')")
    public ApiResponse<List<BrandDestinationResponse>> listDestinations(
            @PathVariable UUID id, CurrentUser currentUser) {
        return success(brandService.listDestinations(id, currentUser));
    }

    @PostMapping("/{id}/destinations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('brand.manage')")
    public ApiResponse<BrandDestinationResponse> createDestination(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody UpsertBrandDestinationRequest request) {
        return success(brandService.createDestination(id, request, currentUser));
    }

    @PatchMapping("/{id}/destinations/{destinationId}")
    @PreAuthorize("hasAuthority('brand.manage')")
    public ApiResponse<BrandDestinationResponse> updateDestination(
            @PathVariable UUID id,
            @PathVariable UUID destinationId,
            CurrentUser currentUser,
            @Valid @RequestBody UpsertBrandDestinationRequest request) {
        return success(brandService.updateDestination(id, destinationId, request, currentUser));
    }

    @DeleteMapping("/{id}/destinations/{destinationId}")
    @PreAuthorize("hasAuthority('brand.manage')")
    public ApiResponse<Void> deleteDestination(
            @PathVariable UUID id, @PathVariable UUID destinationId, CurrentUser currentUser) {
        brandService.deleteDestination(id, destinationId, currentUser);
        return success(null);
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
