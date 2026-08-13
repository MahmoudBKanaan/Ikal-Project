package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.menu.dto.PublicBrandResponse;
import com.ikal.ops.menu.dto.PublicMenuCatalogResponse;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.PublicOutletResponse;
import com.ikal.ops.menu.service.MenuPublicQueryService;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public")
public class PublicMenuController {
    private final MenuPublicQueryService queries;

    public PublicMenuController(MenuPublicQueryService queries) {
        this.queries = Objects.requireNonNull(queries, "queries is required");
    }

    @GetMapping("/brands")
    public ApiResponse<List<PublicBrandResponse>> listBrands() {
        return ApiResponse.success(queries.listBrands(locale()));
    }

    @GetMapping("/brands/{brandCode}")
    public ApiResponse<PublicBrandResponse> getBrand(@PathVariable String brandCode) {
        return ApiResponse.success(queries.getBrand(brandCode, locale()));
    }

    @GetMapping("/brands/{brandCode}/outlets")
    public ApiResponse<List<PublicOutletResponse>> getBrandOutlets(@PathVariable String brandCode) {
        return ApiResponse.success(queries.getBrandOutlets(brandCode, locale()));
    }

    @GetMapping("/brands/{brandCode}/menu")
    public ApiResponse<PublicMenuCatalogResponse> getBrandMenu(@PathVariable String brandCode) {
        return ApiResponse.success(queries.getBrandMenu(brandCode, locale()));
    }

    @GetMapping("/menu-items/{id}")
    public ApiResponse<PublicMenuItemDetailResponse> getMenuItem(@PathVariable UUID id) {
        return ApiResponse.success(queries.getMenuItem(id, locale()));
    }

    private static String locale() {
        return RequestContextHolder.get().map(context -> context.locale())
                .orElse(ApiMeta.DEFAULT_LOCALE);
    }
}
