package com.ikal.ops.menu.service;

import com.ikal.ops.menu.dto.PublicBrandResponse;
import com.ikal.ops.menu.dto.PublicMenuCatalogResponse;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import java.util.List;
import java.util.UUID;

public interface MenuPublicQueryService {
    List<PublicBrandResponse> listBrands(String locale);

    PublicBrandResponse getBrand(String brandCode, String locale);

    PublicMenuCatalogResponse getBrandMenu(String brandCode, String locale);

    PublicMenuItemDetailResponse getMenuItem(UUID menuItemId, String locale);
}
