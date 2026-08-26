package com.ikal.ops.delivery.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.delivery.domain.CourierAvailability;
import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.delivery.domain.DeliveryZoneStatus;
import com.ikal.ops.delivery.dto.AssignCourierRequest;
import com.ikal.ops.delivery.dto.CourierCreateRequest;
import com.ikal.ops.delivery.dto.CourierResponse;
import com.ikal.ops.delivery.dto.CourierUpdateRequest;
import com.ikal.ops.delivery.dto.CarrierAssignmentPolicyRequest;
import com.ikal.ops.delivery.dto.CarrierAssignmentPolicyResponse;
import com.ikal.ops.delivery.dto.DeliveryDetail;
import com.ikal.ops.delivery.dto.DeliveryFailureRequest;
import com.ikal.ops.delivery.dto.DeliveryLocationRequest;
import com.ikal.ops.delivery.dto.DeliverySummary;
import com.ikal.ops.delivery.dto.DeliveryZoneRequest;
import com.ikal.ops.delivery.dto.DeliveryZoneResponse;
import com.ikal.ops.delivery.service.DeliveryManagementService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DeliveryManagementController {
    private final DeliveryManagementService service;
    public DeliveryManagementController(DeliveryManagementService service) { this.service = service; }

    @GetMapping("/delivery/zones")
    @Operation(operationId = "searchDeliveryZones")
    @PreAuthorize("hasAnyAuthority('delivery.read','delivery.manage')")
    public ApiResponse<List<DeliveryZoneResponse>> searchDeliveryZones(CurrentUser user,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) DeliveryZoneStatus status) {
        return ApiResponse.success(service.searchZones(outletId, status, user));
    }
    @PostMapping("/delivery/zones")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createDeliveryZone")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<DeliveryZoneResponse> createDeliveryZone(CurrentUser user,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody DeliveryZoneRequest request) {
        return ApiResponse.success(service.createZone(request, key, user));
    }
    @PatchMapping("/delivery/zones/{id}")
    @Operation(operationId = "updateDeliveryZone")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<DeliveryZoneResponse> updateDeliveryZone(CurrentUser user, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody DeliveryZoneRequest request) {
        return ApiResponse.success(service.updateZone(id, request, key, user));
    }
    @GetMapping("/delivery/couriers")
    @Operation(operationId = "searchDeliveryCouriers")
    @PreAuthorize("hasAnyAuthority('delivery.read','delivery.manage')")
    public ApiResponse<List<CourierResponse>> searchDeliveryCouriers(CurrentUser user,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) CourierAvailability availability) {
        return ApiResponse.success(service.searchCouriers(outletId, availability, user));
    }
    @PostMapping("/delivery/couriers")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createDeliveryCourier")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<CourierResponse> createDeliveryCourier(CurrentUser user,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody CourierCreateRequest request) {
        return ApiResponse.success(service.createCourier(request, key, user));
    }
    @PatchMapping("/delivery/couriers/{id}")
    @Operation(operationId = "updateDeliveryCourier")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<CourierResponse> updateDeliveryCourier(CurrentUser user, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody CourierUpdateRequest request) {
        return ApiResponse.success(service.updateCourier(id, request, key, user));
    }
    @GetMapping("/delivery/carriers")
    @Operation(operationId = "searchDeliveryCarriers")
    @PreAuthorize("hasAnyAuthority('delivery.read','delivery.manage')")
    public ApiResponse<List<CourierResponse>> searchDeliveryCarriers(CurrentUser user,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) CourierAvailability availability) {
        return ApiResponse.success(service.searchCouriers(outletId, availability, user));
    }
    @PostMapping("/delivery/carriers")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createDeliveryCarrier")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<CourierResponse> createDeliveryCarrier(CurrentUser user,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CourierCreateRequest request) {
        return ApiResponse.success(service.createCourier(request, key, user));
    }
    @PatchMapping("/delivery/carriers/{id}")
    @Operation(operationId = "updateDeliveryCarrier")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<CourierResponse> updateDeliveryCarrier(CurrentUser user,
            @PathVariable UUID id, @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CourierUpdateRequest request) {
        return ApiResponse.success(service.updateCourier(id, request, key, user));
    }
    @DeleteMapping("/delivery/carriers/{id}")
    @Operation(operationId = "deleteDeliveryCarrier")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<CourierResponse> deleteDeliveryCarrier(CurrentUser user,
            @PathVariable UUID id, @RequestParam long version,
            @RequestHeader("Idempotency-Key") String key) {
        return ApiResponse.success(service.deleteCourier(id, version, key, user));
    }
    @GetMapping("/delivery/carrier-assignment-policy")
    @Operation(operationId = "getCarrierAssignmentPolicy")
    @PreAuthorize("hasAnyAuthority('delivery.read','delivery.manage')")
    public ApiResponse<CarrierAssignmentPolicyResponse> getCarrierAssignmentPolicy(
            CurrentUser user, @RequestParam UUID outletId) {
        return ApiResponse.success(service.getCarrierAssignmentPolicy(outletId, user));
    }
    @PutMapping("/delivery/carrier-assignment-policy")
    @Operation(operationId = "updateCarrierAssignmentPolicy")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<CarrierAssignmentPolicyResponse> updateCarrierAssignmentPolicy(
            CurrentUser user, @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CarrierAssignmentPolicyRequest request) {
        return ApiResponse.success(service.updateCarrierAssignmentPolicy(request, key, user));
    }
    @GetMapping("/deliveries")
    @Operation(operationId = "searchDeliveries")
    @PreAuthorize("hasAnyAuthority('delivery.read','delivery.manage')")
    public ApiResponse<List<DeliverySummary>> searchDeliveries(CurrentUser user,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) UUID orderId,
            @RequestParam(required = false) DeliveryStatus status) {
        return ApiResponse.success(service.searchDeliveries(outletId, status, user).stream()
                .filter(delivery -> orderId == null || orderId.equals(delivery.orderId()))
                .toList());
    }
    @GetMapping("/deliveries/{id}")
    @Operation(operationId = "getDelivery")
    @PreAuthorize("hasAnyAuthority('delivery.read','delivery.manage')")
    public ApiResponse<DeliveryDetail> getDelivery(CurrentUser user, @PathVariable UUID id) {
        return ApiResponse.success(service.getDelivery(id, user));
    }
    @PostMapping("/deliveries/{id}/assign")
    @Operation(operationId = "assignDeliveryCourier")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<DeliveryDetail> assignDeliveryCourier(CurrentUser user, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody AssignCourierRequest request) {
        return ApiResponse.success(service.assign(id, request, key, user));
    }
    @PostMapping("/deliveries/{id}/picked-up")
    @Operation(operationId = "markDeliveryPickedUp")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<DeliveryDetail> markDeliveryPickedUp(CurrentUser user, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key) { return ApiResponse.success(service.pickedUp(id, key, user)); }
    @PostMapping("/deliveries/{id}/out-for-delivery")
    @Operation(operationId = "markDeliveryOutForDelivery")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<DeliveryDetail> markDeliveryOutForDelivery(CurrentUser user, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key) { return ApiResponse.success(service.outForDelivery(id, key, user)); }
    @PostMapping("/deliveries/{id}/delivered")
    @Operation(operationId = "markDeliveryDelivered")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<DeliveryDetail> markDeliveryDelivered(CurrentUser user, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key) { return ApiResponse.success(service.delivered(id, key, user)); }
    @PostMapping("/deliveries/{id}/failed")
    @Operation(operationId = "markDeliveryFailed")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<DeliveryDetail> markDeliveryFailed(CurrentUser user, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody DeliveryFailureRequest request) {
        return ApiResponse.success(service.failed(id, request, key, user));
    }
    @PostMapping("/deliveries/{id}/location")
    @Operation(operationId = "updateDeliveryLocation")
    @PreAuthorize("hasAuthority('delivery.manage')")
    public ApiResponse<DeliveryDetail> updateDeliveryLocation(CurrentUser user, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody DeliveryLocationRequest request) {
        return ApiResponse.success(service.updateLocation(id, request, key, user));
    }
}
