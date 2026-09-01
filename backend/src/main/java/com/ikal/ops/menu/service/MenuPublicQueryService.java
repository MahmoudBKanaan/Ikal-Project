package com.ikal.ops.menu.service;

import com.ikal.ops.menu.dto.PublicBrandResponse;
import com.ikal.ops.menu.dto.PublicMenuCatalogResponse;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.PublicOutletResponse;
import java.util.List;
import java.util.UUID;

public interface MenuPublicQueryService {
    List<PublicBrandResponse> listBrands(String locale);

    PublicBrandResponse getBrand(String brandCode, String locale);

    List<PublicOutletResponse> getBrandOutlets(String brandCode, String locale);

    PublicMenuCatalogResponse getBrandMenu(String brandCode, String locale);

    default PublicMenuCatalogResponse getBrandMenu(
            String brandCode, String salesChannelCode, String locale) {
        return getBrandMenu(brandCode, locale);
    }

    PublicMenuItemDetailResponse getMenuItem(UUID menuItemId, String locale);

    default PublicMenuItemDetailResponse getMenuItem(
            UUID menuItemId, String salesChannelCode, String locale) {
        return getMenuItem(menuItemId, locale);
    }

    /** Builds the customer-facing shape without applying anonymous publication eligibility. */
    PublicMenuItemDetailResponse previewMenuItem(UUID menuItemId, String locale);
}
