package com.ikal.ops.menu.dto;

import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandType;

public record PublicBrandResponse(
        String brandCode,
        String nameEn,
        String nameAr,
        String displayName,
        BrandType brandType,
        BrandPositioning positioning,
        String descriptionEn,
        String descriptionAr,
        String displayDescription,
        String imageUrl,
        String phone,
        String email,
        String googleMapsUrl,
        String instagramUrl,
        String tiktokUrl,
        String snapchatUrl,
        String whatsappUrl) {

    public PublicBrandResponse(
            String brandCode,
            String nameEn,
            String nameAr,
            String displayName,
            BrandType brandType,
            BrandPositioning positioning,
            String descriptionEn,
            String descriptionAr,
            String displayDescription) {
        this(brandCode, nameEn, nameAr, displayName, brandType, positioning,
                descriptionEn, descriptionAr, displayDescription,
                null, null, null, null, null, null, null, null);
    }
}
