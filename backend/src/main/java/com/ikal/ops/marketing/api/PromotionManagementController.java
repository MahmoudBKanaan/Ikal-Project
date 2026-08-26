package com.ikal.ops.marketing.api;

import static com.ikal.ops.marketing.dto.PromotionDtos.*;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.marketing.service.PromotionManagementService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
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
@RequestMapping("/api/v1")
public class PromotionManagementController {
    private final PromotionManagementService service;
    public PromotionManagementController(PromotionManagementService service) { this.service = service; }

    @GetMapping("/promotions")
    @PreAuthorize("hasAnyAuthority('promotion.read','promotion.manage')")
    @Operation(operationId = "searchPromotionCampaigns")
    public ApiResponse<List<CampaignResponse>> campaigns(@RequestParam UUID brandId,
            @RequestParam(required = false) String status, @RequestParam(required = false) String query,
            CurrentUser user) { return ApiResponse.success(service.search(brandId, status, query, user)); }

    @GetMapping("/promotions/options")
    @PreAuthorize("hasAnyAuthority('promotion.read','promotion.manage')")
    @Operation(operationId = "getPromotionCampaignOptions")
    public ApiResponse<CampaignOptionsResponse> options(
            @RequestParam UUID brandId, CurrentUser user) {
        return ApiResponse.success(service.options(brandId, user));
    }

    @PostMapping("/promotions") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('promotion.manage')")
    @Operation(operationId = "createPromotionCampaign")
    public ApiResponse<CampaignResponse> create(@Valid @RequestBody CampaignWriteRequest request,
            CurrentUser user) { return ApiResponse.success(service.create(request, user)); }

    @GetMapping("/promotions/{id}")
    @PreAuthorize("hasAnyAuthority('promotion.read','promotion.manage')")
    @Operation(operationId = "getPromotionCampaign")
    public ApiResponse<CampaignResponse> detail(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(service.get(id, user));
    }

    @PatchMapping("/promotions/{id}")
    @PreAuthorize("hasAuthority('promotion.manage')")
    @Operation(operationId = "updatePromotionCampaign")
    public ApiResponse<CampaignResponse> update(@PathVariable UUID id,
            @Valid @RequestBody CampaignWriteRequest request, CurrentUser user) {
        return ApiResponse.success(service.update(id, request, user));
    }

    @PostMapping("/promotions/{id}/simulate")
    @PreAuthorize("hasAuthority('promotion.manage')")
    @Operation(operationId = "simulatePromotionCampaign")
    public ApiResponse<SimulationResponse> simulate(@PathVariable UUID id,
            @Valid @RequestBody SimulationRequest request, CurrentUser user) {
        return ApiResponse.success(service.simulate(id, request, user));
    }

    @PostMapping("/promotions/{id}/publish")
    @PreAuthorize("hasAuthority('promotion.manage')")
    @Operation(operationId = "publishPromotionCampaign")
    public ApiResponse<CampaignResponse> publish(@PathVariable UUID id,
            @Valid @RequestBody PublicationRequest request, CurrentUser user) {
        return ApiResponse.success(service.publish(id, request, user));
    }

    @PostMapping("/promotions/{id}/deactivate")
    @PreAuthorize("hasAuthority('promotion.manage')")
    @Operation(operationId = "deactivatePromotionCampaign")
    public ApiResponse<CampaignResponse> deactivate(@PathVariable UUID id,
            @Valid @RequestBody DeactivationRequest request, CurrentUser user) {
        return ApiResponse.success(service.deactivate(id, request, user));
    }

    @GetMapping("/coupons")
    @PreAuthorize("hasAnyAuthority('promotion.read','promotion.manage')")
    @Operation(operationId = "searchPromotionCoupons")
    public ApiResponse<List<CouponResponse>> coupons(@RequestParam UUID promotionId,
            @RequestParam(required = false) String status, CurrentUser user) {
        return ApiResponse.success(service.coupons(promotionId, status, user));
    }

    @PostMapping("/coupons") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('promotion.manage')")
    @Operation(operationId = "createPromotionCoupon")
    public ApiResponse<CouponResponse> createCoupon(@Valid @RequestBody CouponCreateRequest request,
            CurrentUser user) { return ApiResponse.success(service.createCoupon(request, user)); }

    @PostMapping("/coupons/batches") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('promotion.manage')")
    @Operation(operationId = "createPromotionCouponBatch")
    public ApiResponse<CouponBatchResponse> createBatch(@Valid @RequestBody CouponBatchRequest request,
            CurrentUser user) { return ApiResponse.success(service.createBatch(request, user)); }

    @PostMapping("/coupons/{id}/deactivate")
    @PreAuthorize("hasAuthority('promotion.manage')")
    @Operation(operationId = "deactivatePromotionCoupon")
    public ApiResponse<CouponResponse> deactivateCoupon(@PathVariable UUID id,
            @Valid @RequestBody DeactivationRequest request, CurrentUser user) {
        return ApiResponse.success(service.deactivateCoupon(id, request, user));
    }

    @GetMapping("/coupons/redemptions")
    @PreAuthorize("hasAnyAuthority('promotion.read','promotion.manage')")
    @Operation(operationId = "searchPromotionCouponRedemptions")
    public ApiResponse<List<RedemptionResponse>> redemptions(
            @RequestParam(required = false) UUID promotionId,
            @RequestParam(required = false) UUID couponId,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to, CurrentUser user) {
        return ApiResponse.success(service.redemptions(promotionId, couponId, customerId, from, to, user));
    }
}
