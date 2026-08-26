package com.ikal.ops.brand.service;

import com.ikal.ops.brand.dto.BrandDestinationResponse;
import com.ikal.ops.brand.dto.BrandResponse;
import com.ikal.ops.brand.dto.BrandSearchQuery;
import com.ikal.ops.brand.dto.BrandSummary;
import com.ikal.ops.brand.dto.CreateBrandCommand;
import com.ikal.ops.brand.dto.UpdateBrandCommand;
import com.ikal.ops.brand.dto.UpsertBrandDestinationRequest;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface BrandService {

    BrandResponse createBrand(CreateBrandCommand command, CurrentUser user);

    BrandResponse updateBrand(UUID id, UpdateBrandCommand command, CurrentUser user);

    BrandResponse activateBrand(UUID id, CurrentUser user);

    BrandResponse deactivateBrand(UUID id, String reason, CurrentUser user);

    BrandResponse getBrand(UUID id, CurrentUser user);

    List<BrandResponse> searchBrands(BrandSearchQuery query, CurrentUser user);

    List<BrandSummary> searchBrandSummaries(BrandSearchQuery query, CurrentUser user);

    List<BrandDestinationResponse> listDestinations(UUID brandId, CurrentUser user);

    BrandDestinationResponse createDestination(
            UUID brandId, UpsertBrandDestinationRequest request, CurrentUser user);

    BrandDestinationResponse updateDestination(
            UUID brandId, UUID destinationId, UpsertBrandDestinationRequest request, CurrentUser user);

    void deleteDestination(UUID brandId, UUID destinationId, CurrentUser user);
}
