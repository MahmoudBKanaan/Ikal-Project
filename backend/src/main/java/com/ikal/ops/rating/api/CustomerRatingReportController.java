package com.ikal.ops.rating.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.rating.dto.RatingReportRequest;
import com.ikal.ops.rating.dto.RatingReportResponse;
import com.ikal.ops.rating.service.RatingModerationService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customer/ratings")
public class CustomerRatingReportController {
    private final RatingModerationService service;
    public CustomerRatingReportController(RatingModerationService service){this.service=service;}
    @PostMapping("/{id}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "reportRating",
            responses = @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Standard failure envelope (stable codes: resource.conflict)"))
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<RatingReportResponse> reportRating(@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody RatingReportRequest request,CurrentUser user){return ApiResponse.success(service.report(id,request,key,user));}
}
