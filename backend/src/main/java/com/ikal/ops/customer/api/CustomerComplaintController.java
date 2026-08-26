package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.complaint.dto.CustomerComplaintDetail;
import com.ikal.ops.complaint.dto.CustomerComplaintMessage;
import com.ikal.ops.complaint.dto.CustomerComplaintSummary;
import com.ikal.ops.complaint.dto.CreateCustomerComplaintRequest;
import com.ikal.ops.complaint.service.CustomerComplaintCreationService;
import com.ikal.ops.complaint.service.CustomerComplaintDetailService;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import com.ikal.ops.common.context.ClientIpResolver;
import com.ikal.ops.common.ratelimit.PublicFormRateLimits;
import com.ikal.ops.customer.service.CustomerComplaintListService;
import com.ikal.ops.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/complaints")
public class CustomerComplaintController {
    private final CustomerComplaintListService complaintListService;
    private final CustomerComplaintCreationService complaintCreationService;
    private final CustomerComplaintDetailService complaintDetailService;
    private final PublicFormRateLimits rateLimits;
    private final ClientIpResolver clientIpResolver;

    public CustomerComplaintController(
            CustomerComplaintListService complaintListService,
            CustomerComplaintCreationService complaintCreationService,
            CustomerComplaintDetailService complaintDetailService,
            PublicFormRateLimits rateLimits,
            ClientIpResolver clientIpResolver) {
        this.complaintListService = Objects.requireNonNull(
                complaintListService, "complaintListService is required");
        this.complaintCreationService = Objects.requireNonNull(
                complaintCreationService, "complaintCreationService is required");
        this.complaintDetailService = Objects.requireNonNull(
                complaintDetailService, "complaintDetailService is required");
        this.rateLimits = Objects.requireNonNull(rateLimits, "rateLimits is required");
        this.clientIpResolver = Objects.requireNonNull(clientIpResolver, "clientIpResolver is required");
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<CustomerComplaintSummary>> list(
            CurrentUser currentUser,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success(complaintListService.list(
                PaginationRequest.of(page, size), currentUser));
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerComplaintDetail> get(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(complaintDetailService.get(id, currentUser));
    }

    @GetMapping(value = "/{id}/messages", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<CustomerComplaintMessage>> messages(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(complaintDetailService.messages(id, currentUser));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerComplaintSummary> create(
            CurrentUser currentUser,
            @Valid @RequestBody CreateCustomerComplaintRequest request,
            HttpServletRequest httpRequest) {
        rateLimits.complaint(
                currentUser.userId().toString(), clientIpResolver.resolve(httpRequest));
        return ApiResponse.success(CustomerComplaintSummary.from(
                complaintCreationService.create(request.toCommand(), currentUser)));
    }
}
