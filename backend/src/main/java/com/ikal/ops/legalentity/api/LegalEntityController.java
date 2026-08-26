package com.ikal.ops.legalentity.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import com.ikal.ops.legalentity.dto.CreateLegalEntityRequest;
import com.ikal.ops.legalentity.dto.LegalEntityResponse;
import com.ikal.ops.legalentity.dto.LegalEntitySearchRequest;
import com.ikal.ops.legalentity.dto.LegalEntitySummary;
import com.ikal.ops.legalentity.dto.LifecycleReasonRequest;
import com.ikal.ops.legalentity.dto.UpdateLegalEntityRequest;
import com.ikal.ops.legalentity.service.LegalEntityService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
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
@RequestMapping("/api/v1/legal-entities")
public class LegalEntityController {

    private final LegalEntityService legalEntityService;

    public LegalEntityController(LegalEntityService legalEntityService) {
        this.legalEntityService = Objects.requireNonNull(legalEntityService, "legalEntityService is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('legal_entity.read')")
    public ApiResponse<List<LegalEntitySummary>> searchLegalEntities(
            CurrentUser currentUser,
            @RequestParam UUID ikalCompanyId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) LegalEntityStatus status,
            @RequestParam(required = false) String query) {
        LegalEntitySearchRequest request = new LegalEntitySearchRequest(ikalCompanyId, brandId, status, query);
        return success(legalEntityService.searchLegalEntities(request.toQuery(), currentUser).stream()
                .map(LegalEntitySummary::from).toList());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('legal_entity.read')")
    public ApiResponse<LegalEntityResponse> getLegalEntity(@PathVariable UUID id, CurrentUser currentUser) {
        return success(legalEntityService.getLegalEntity(id, currentUser));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('legal_entity.manage')")
    public ApiResponse<LegalEntityResponse> createLegalEntity(
            CurrentUser currentUser, @Valid @RequestBody CreateLegalEntityRequest request) {
        LegalEntityResponse response = legalEntityService.createLegalEntity(request.toCommand(), currentUser);
        return success(response);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('legal_entity.manage')")
    public ApiResponse<LegalEntityResponse> updateLegalEntity(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody UpdateLegalEntityRequest request) {
        LegalEntityResponse response = legalEntityService.updateLegalEntity(id, request.toCommand(), currentUser);
        return success(response);
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('legal_entity.manage')")
    public ApiResponse<LegalEntityResponse> activateLegalEntity(@PathVariable UUID id, CurrentUser currentUser) {
        return success(legalEntityService.activateLegalEntity(id, currentUser));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('legal_entity.manage')")
    public ApiResponse<LegalEntityResponse> deactivateLegalEntity(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody LifecycleReasonRequest request) {
        return success(legalEntityService.deactivateLegalEntity(id, request.reason(), currentUser));
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
