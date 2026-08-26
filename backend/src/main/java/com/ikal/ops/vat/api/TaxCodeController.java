package com.ikal.ops.vat.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.vat.dto.TaxCodeResponse;
import com.ikal.ops.vat.dto.TaxCodeWriteRequest;
import com.ikal.ops.vat.service.VatManagementService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tax/codes")
public class TaxCodeController {
    private final VatManagementService vat;

    public TaxCodeController(VatManagementService vat) {
        this.vat = Objects.requireNonNull(vat, "vat is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('vat.read')")
    @Operation(operationId = "searchTaxCodes")
    public ApiResponse<List<TaxCodeResponse>> list(
            CurrentUser user, @RequestParam UUID legalEntityId) {
        return ApiResponse.success(vat.listCodes(legalEntityId, user));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('vat.manage')")
    @Operation(operationId = "createTaxCode")
    public ApiResponse<TaxCodeResponse> create(
            CurrentUser user, @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody TaxCodeWriteRequest request) {
        return ApiResponse.success(vat.createCode(request, user));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('vat.manage')")
    @Operation(operationId = "updateTaxCode")
    public ApiResponse<TaxCodeResponse> update(
            CurrentUser user, @PathVariable UUID id, @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody TaxCodeWriteRequest request) {
        return ApiResponse.success(vat.updateCode(id, request, user));
    }
}
