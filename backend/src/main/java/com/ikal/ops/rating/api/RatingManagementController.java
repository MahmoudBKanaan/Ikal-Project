package com.ikal.ops.rating.api;

import com.ikal.ops.common.api.*;
import com.ikal.ops.customer.domain.RatingStatus;
import com.ikal.ops.rating.dto.*;
import com.ikal.ops.rating.service.RatingModerationService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ratings")
public class RatingManagementController {
    private final RatingModerationService service;
    public RatingManagementController(RatingModerationService service){this.service=service;}
    @GetMapping
    @Operation(operationId="searchRatings")
    @PreAuthorize("hasAuthority('rating.moderate')")
    public ApiResponse<PageResponse<RatingSummary>> searchRatings(CurrentUser user,
            @RequestParam(required=false) UUID customerId,@RequestParam(required=false) UUID orderId,
            @RequestParam(required=false) UUID menuItemId,@RequestParam(required=false) UUID brandId,
            @RequestParam(required=false) UUID outletId,@RequestParam(required=false) UUID kitchenId,
            @RequestParam(required=false) RatingStatus status,@RequestParam(required=false) Integer score,
            @RequestParam(defaultValue="false") boolean reportedOnly,@RequestParam(required=false) Integer page,
            @RequestParam(required=false) Integer size){return ApiResponse.success(service.search(new RatingSearchQuery(customerId,orderId,menuItemId,brandId,outletId,kitchenId,status,score,reportedOnly,PaginationRequest.of(page,size)),user));}
    @GetMapping("/{id}")
    @Operation(operationId="getRating")
    @PreAuthorize("hasAuthority('rating.moderate')")
    public ApiResponse<RatingDetail> getRating(@PathVariable UUID id,CurrentUser user){return ApiResponse.success(service.get(id,user));}
    @PostMapping("/{id}/publish")
    @Operation(operationId="publishRating")
    @PreAuthorize("hasAuthority('rating.moderate')")
    public ApiResponse<RatingDetail> publishRating(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,CurrentUser user){return ApiResponse.success(service.publish(id,key,user));}
    @PostMapping("/{id}/hide")
    @Operation(operationId="hideRating")
    @PreAuthorize("hasAuthority('rating.moderate')")
    public ApiResponse<RatingDetail> hideRating(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody RatingModerationRequest request,CurrentUser user){return ApiResponse.success(service.hide(id,request,key,user));}
    @PostMapping("/{id}/reject")
    @Operation(operationId="rejectRating")
    @PreAuthorize("hasAuthority('rating.moderate')")
    public ApiResponse<RatingDetail> rejectRating(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody RatingModerationRequest request,CurrentUser user){return ApiResponse.success(service.reject(id,request,key,user));}
}
