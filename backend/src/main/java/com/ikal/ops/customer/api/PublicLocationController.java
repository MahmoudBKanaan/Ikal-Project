package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.customer.dto.LocationCityResponse;
import com.ikal.ops.customer.dto.LocationNeighborhoodResponse;
import com.ikal.ops.customer.service.LocationCatalogueService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Objects;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/locations")
public class PublicLocationController {
    private final LocationCatalogueService locations;

    public PublicLocationController(LocationCatalogueService locations) {
        this.locations = Objects.requireNonNull(locations, "locations is required");
    }

    @GetMapping("/cities")
    @Operation(operationId = "searchSaudiCities")
    public ApiResponse<PageResponse<LocationCityResponse>> cities(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success(locations.searchCities(
                query, currentLocale(), PaginationRequest.of(page, size)));
    }

    @GetMapping("/cities/{cityId}")
    @Operation(operationId = "getSaudiCity")
    public ApiResponse<LocationCityResponse> city(@PathVariable UUID cityId) {
        return ApiResponse.success(locations.getCity(cityId, currentLocale()));
    }

    @GetMapping("/cities/{cityId}/neighborhoods")
    @Operation(operationId = "searchSaudiNeighborhoods")
    public ApiResponse<PageResponse<LocationNeighborhoodResponse>> neighborhoods(
            @PathVariable UUID cityId,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success(locations.searchNeighborhoods(
                cityId, query, currentLocale(), PaginationRequest.of(page, size)));
    }

    private static String currentLocale() {
        return RequestContextHolder.get()
                .map(context -> context.locale())
                .orElse(ApiMeta.DEFAULT_LOCALE);
    }
}
