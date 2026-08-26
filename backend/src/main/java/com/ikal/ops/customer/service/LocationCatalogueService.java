package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.customer.dto.CanonicalLocation;
import com.ikal.ops.customer.dto.LocationCityResponse;
import com.ikal.ops.customer.dto.LocationNeighborhoodResponse;
import com.ikal.ops.customer.domain.SaudiCity;
import com.ikal.ops.customer.domain.SaudiNeighborhood;
import java.util.UUID;

public interface LocationCatalogueService {
    PageResponse<LocationCityResponse> searchCities(
            String query, String locale, PaginationRequest pagination);

    PageResponse<LocationNeighborhoodResponse> searchNeighborhoods(
            UUID cityId, String query, String locale, PaginationRequest pagination);

    LocationCityResponse getCity(UUID cityId, String locale);

    CanonicalLocation requireActivePair(UUID cityId, UUID neighborhoodId);

    SaudiCity requireActiveCity(UUID cityId);

    SaudiNeighborhood requireActiveNeighborhood(UUID neighborhoodId);
}
