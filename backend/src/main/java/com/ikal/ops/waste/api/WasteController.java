package com.ikal.ops.waste.api;

import static com.ikal.ops.waste.dto.WasteDtos.*;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.waste.service.WasteService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/waste")
public class WasteController {
 private final WasteService waste;public WasteController(WasteService waste){this.waste=waste;}
 @GetMapping("/events")
 @PreAuthorize("hasAuthority('waste.manage')")
 @Operation(operationId="searchWasteEvents")
 public ApiResponse<List<WasteEventResponse>> searchWasteEvents(CurrentUser user){return ApiResponse.success(waste.search(user));}
 @PostMapping("/events")
 @ResponseStatus(HttpStatus.CREATED)
 @PreAuthorize("hasAuthority('waste.manage')")
 @Operation(operationId="createWasteEvent")
 public ApiResponse<WasteEventResponse> createWasteEvent(@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody WasteEventRequest request,CurrentUser user){return ApiResponse.success(waste.create(request,key,user));}
 @GetMapping("/events/{id}")
 @PreAuthorize("hasAuthority('waste.manage')")
 @Operation(operationId="getWasteEvent")
 public ApiResponse<WasteEventResponse> getWasteEvent(@PathVariable UUID id,CurrentUser user){return ApiResponse.success(waste.get(id,user));}
 @PatchMapping("/events/{id}")
 @PreAuthorize("hasAuthority('waste.manage')")
 @Operation(operationId="updateWasteEvent")
 public ApiResponse<WasteEventResponse> updateWasteEvent(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody WasteEventRequest request,CurrentUser user){return ApiResponse.success(waste.update(id,request,key,user));}
 @PostMapping("/events/{id}/approve")
 @PreAuthorize("hasAuthority('waste.manage')")
 @Operation(operationId="approveWasteEvent")
 public ApiResponse<WasteEventResponse> approveWasteEvent(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,CurrentUser user){return ApiResponse.success(waste.approve(id,key,user));}
 @PostMapping("/events/{id}/reject")
 @PreAuthorize("hasAuthority('waste.manage')")
 @Operation(operationId="rejectWasteEvent")
 public ApiResponse<WasteEventResponse> rejectWasteEvent(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody RejectWasteEventRequest request,CurrentUser user){return ApiResponse.success(waste.reject(id,request,key,user));}
}
