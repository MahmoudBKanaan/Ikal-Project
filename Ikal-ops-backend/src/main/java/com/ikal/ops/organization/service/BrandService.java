package com.ikal.ops.organization.service;

import com.ikal.ops.organization.dto.BrandResponse;
import com.ikal.ops.organization.dto.BrandSearchQuery;
import com.ikal.ops.organization.dto.CreateBrandCommand;
import com.ikal.ops.organization.dto.UpdateBrandCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface BrandService {

    BrandResponse createBrand(CreateBrandCommand command, CurrentUser user);

    BrandResponse updateBrand(UUID id, UpdateBrandCommand command, CurrentUser user);

    BrandResponse getBrand(UUID id, CurrentUser user);

    List<BrandResponse> searchBrands(BrandSearchQuery query, CurrentUser user);
}
