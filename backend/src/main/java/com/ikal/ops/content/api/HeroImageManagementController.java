package com.ikal.ops.content.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.content.dto.HeroImageDtos.CreateRequest;
import com.ikal.ops.content.dto.HeroImageDtos.ManagementResponse;
import com.ikal.ops.content.dto.HeroImageDtos.ReorderRequest;
import com.ikal.ops.content.service.HeroImageManagementService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/content/hero-images")
@PreAuthorize("hasAuthority('content.manage')")
public class HeroImageManagementController {
    private final HeroImageManagementService service;

    public HeroImageManagementController(HeroImageManagementService service) {
        this.service = Objects.requireNonNull(service);
    }

    @GetMapping
    public ApiResponse<List<ManagementResponse>> list(
            @RequestParam UUID brandId, CurrentUser currentUser) {
        return ApiResponse.success(service.list(brandId, currentUser).stream()
                .map(ManagementResponse::from).toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('content.manage') and hasAuthority('file.manage')")
    public ApiResponse<ManagementResponse> create(
            @Valid @RequestBody CreateRequest request, CurrentUser currentUser) {
        return ApiResponse.success(ManagementResponse.from(service.create(
                request.brandId(), request.fileAssetId(), request.altTextEn(),
                request.altTextAr(), currentUser)));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(@PathVariable UUID id, CurrentUser currentUser) {
        service.remove(id, currentUser);
        return ApiResponse.success(null);
    }

    @PutMapping("/order")
    public ApiResponse<List<ManagementResponse>> reorder(
            @Valid @RequestBody ReorderRequest request, CurrentUser currentUser) {
        return ApiResponse.success(service.reorder(
                request.brandId(), request.imageIds(), currentUser).stream()
                .map(ManagementResponse::from).toList());
    }
}
