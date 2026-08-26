package com.ikal.ops.brand.api;

import com.ikal.ops.brand.dto.BrandContactResponse;
import com.ikal.ops.brand.dto.UpsertBrandContactRequest;
import com.ikal.ops.brand.service.BrandContactService;
import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/brands/{brandId}/contact")
public class BrandContactController {

    private final BrandContactService contacts;

    public BrandContactController(BrandContactService contacts) {
        this.contacts = Objects.requireNonNull(contacts, "contacts is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('brand.read')")
    public ApiResponse<BrandContactResponse> get(@PathVariable UUID brandId, CurrentUser currentUser) {
        return success(contacts.get(brandId, currentUser));
    }

    @PutMapping
    @PreAuthorize("hasAuthority('brand.manage')")
    public ApiResponse<BrandContactResponse> upsert(
            @PathVariable UUID brandId,
            CurrentUser currentUser,
            @Valid @RequestBody UpsertBrandContactRequest request) {
        return success(contacts.upsert(brandId, request, currentUser));
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
