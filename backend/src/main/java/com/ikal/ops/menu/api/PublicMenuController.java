package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.menu.dto.PublicBrandResponse;
import com.ikal.ops.menu.dto.PublicMenuCatalogResponse;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.PublicOutletResponse;
import com.ikal.ops.menu.service.MenuPublicQueryService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public")
public class PublicMenuController {
    private static final CacheControl CATALOG_CACHE = CacheControl.maxAge(Duration.ofMinutes(2))
            .cachePublic()
            .mustRevalidate();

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
    public ResponseEntity<ApiResponse<PublicMenuCatalogResponse>> getBrandMenu(
            @PathVariable String brandCode,
            @RequestParam(required = false) String salesChannelCode,
            @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch) {
        PublicMenuCatalogResponse catalog = salesChannelCode == null || salesChannelCode.isBlank()
                ? queries.getBrandMenu(brandCode, locale())
                : queries.getBrandMenu(brandCode, salesChannelCode, locale());
        String etag = catalogEtag(catalog);
        if (etagMatches(ifNoneMatch, etag)) {
            return ResponseEntity.status(304)
                    .cacheControl(CATALOG_CACHE)
                    .varyBy("Accept-Language")
                    .eTag(etag)
                    .build();
        }
        return ResponseEntity.ok()
                .cacheControl(CATALOG_CACHE)
                .varyBy("Accept-Language")
                .eTag(etag)
                .body(ApiResponse.success(catalog));
    }

    private static String catalogEtag(PublicMenuCatalogResponse catalog) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(catalog.toString().getBytes(StandardCharsets.UTF_8));
            return "\"" + HexFormat.of().formatHex(digest) + "\"";
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 must be available", exception);
        }
    }

    private static boolean etagMatches(String ifNoneMatch, String etag) {
        if (ifNoneMatch == null || ifNoneMatch.isBlank()) {
            return false;
        }
        String opaqueEtag = stripEtagQuotes(etag);
        for (String candidate : ifNoneMatch.split(",")) {
            String normalized = candidate.trim();
            if (normalized.startsWith("W/")) {
                normalized = normalized.substring(2);
            }
            if ("*".equals(normalized) || opaqueEtag.equals(stripEtagQuotes(normalized))) {
                return true;
            }
        }
        return false;
    }

    private static String stripEtagQuotes(String value) {
        return value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")
                ? value.substring(1, value.length() - 1)
                : value;
    }

    @GetMapping("/menu-items/{id}")
    public ApiResponse<PublicMenuItemDetailResponse> getMenuItem(
            @PathVariable UUID id,
            @RequestParam(required = false) String salesChannelCode) {
        return ApiResponse.success(salesChannelCode == null || salesChannelCode.isBlank()
                ? queries.getMenuItem(id, locale())
                : queries.getMenuItem(id, salesChannelCode, locale()));
    }

    private static String locale() {
        return RequestContextHolder.get().map(context -> context.locale())
                .orElse(ApiMeta.DEFAULT_LOCALE);
    }
}
