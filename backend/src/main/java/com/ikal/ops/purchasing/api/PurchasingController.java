package com.ikal.ops.purchasing.api;

import static com.ikal.ops.purchasing.dto.PurchasingDtos.*;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.purchasing.service.PurchasingService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/purchasing")
public class PurchasingController {
    private final PurchasingService purchasing;
    public PurchasingController(PurchasingService purchasing){this.purchasing=purchasing;}

    @GetMapping("/items")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="searchPurchasingItems")
    public ApiResponse<List<PurchasingItemOptionResponse>> searchPurchasingItems(CurrentUser user){return ApiResponse.success(purchasing.searchItems(user));}
    @GetMapping("/inventory-destinations")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="searchPurchasingInventoryDestinations")
    public ApiResponse<List<InventoryDestinationResponse>> searchPurchasingInventoryDestinations(CurrentUser user){return ApiResponse.success(purchasing.searchDestinations(user));}

    @GetMapping("/suppliers")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="searchSuppliers")
    public ApiResponse<List<SupplierResponse>> searchSuppliers(CurrentUser user){return ApiResponse.success(purchasing.searchSuppliers(user));}
    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="createSupplier")
    public ApiResponse<SupplierResponse> createSupplier(@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody SupplierRequest request,CurrentUser user){return ApiResponse.success(purchasing.createSupplier(request,key,user));}
    @GetMapping("/suppliers/{id}")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="getSupplier")
    public ApiResponse<SupplierResponse> getSupplier(@PathVariable UUID id,CurrentUser user){return ApiResponse.success(purchasing.getSupplier(id,user));}
    @PatchMapping("/suppliers/{id}")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="updateSupplier")
    public ApiResponse<SupplierResponse> updateSupplier(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody SupplierRequest request,CurrentUser user){return ApiResponse.success(purchasing.updateSupplier(id,request,key,user));}

    @GetMapping("/orders")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="searchPurchaseOrders")
    public ApiResponse<List<PurchaseOrderResponse>> searchPurchaseOrders(CurrentUser user){return ApiResponse.success(purchasing.searchOrders(user));}
    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="createPurchaseOrder")
    public ApiResponse<PurchaseOrderResponse> createPurchaseOrder(@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody PurchaseOrderRequest request,CurrentUser user){return ApiResponse.success(purchasing.createOrder(request,key,user));}
    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="getPurchaseOrder")
    public ApiResponse<PurchaseOrderResponse> getPurchaseOrder(@PathVariable UUID id,CurrentUser user){return ApiResponse.success(purchasing.getOrder(id,user));}
    @PatchMapping("/orders/{id}")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="updatePurchaseOrder")
    public ApiResponse<PurchaseOrderResponse> updatePurchaseOrder(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody PurchaseOrderRequest request,CurrentUser user){return ApiResponse.success(purchasing.updateOrder(id,request,key,user));}
    @PostMapping("/orders/{id}/submit")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="submitPurchaseOrder")
    public ApiResponse<PurchaseOrderResponse> submitPurchaseOrder(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,CurrentUser user){return ApiResponse.success(purchasing.submit(id,key,user));}
    @PostMapping("/orders/{id}/approve")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="approvePurchaseOrder")
    public ApiResponse<PurchaseOrderResponse> approvePurchaseOrder(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,CurrentUser user){return ApiResponse.success(purchasing.approve(id,key,user));}
    @PostMapping("/orders/{id}/cancel")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="cancelPurchaseOrder")
    public ApiResponse<PurchaseOrderResponse> cancelPurchaseOrder(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody CancelPurchaseOrderRequest request,CurrentUser user){return ApiResponse.success(purchasing.cancel(id,request,key,user));}

    @GetMapping("/receipts")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="searchGoodsReceipts")
    public ApiResponse<List<GoodsReceiptResponse>> searchGoodsReceipts(CurrentUser user){return ApiResponse.success(purchasing.searchReceipts(user));}
    @PostMapping("/orders/{id}/receipts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="receiveGoods")
    public ApiResponse<GoodsReceiptResponse> receiveGoods(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody GoodsReceiptRequest request,CurrentUser user){return ApiResponse.success(purchasing.receive(id,request,key,user));}
    @GetMapping("/receipts/{id}")
    @PreAuthorize("hasAuthority('purchasing.manage')")
    @Operation(operationId="getGoodsReceipt")
    public ApiResponse<GoodsReceiptResponse> getGoodsReceipt(@PathVariable UUID id,CurrentUser user){return ApiResponse.success(purchasing.getReceipt(id,user));}
}
