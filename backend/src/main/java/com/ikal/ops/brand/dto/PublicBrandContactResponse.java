package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandContactProfile;

public record PublicBrandContactResponse(
        String brandCode,
        String phone,
        String email,
        String googleMapsUrl,
        String instagramUrl,
        String tiktokUrl,
        String snapchatUrl,
        String imageUrl,
        String whatsappUrl
) {

    public PublicBrandContactResponse(
            String brandCode,
            String phone,
            String email,
            String googleMapsUrl,
            String instagramUrl,
            String tiktokUrl,
            String snapchatUrl) {
        this(brandCode, phone, email, googleMapsUrl, instagramUrl, tiktokUrl,
                snapchatUrl, null, null);
    }

    public static PublicBrandContactResponse from(Brand brand, BrandContactProfile profile) {
        return new PublicBrandContactResponse(
                brand.getBrandCode(),
                profile.getPhone(),
                profile.getEmail(),
                profile.getGoogleMapsUrl(),
                profile.getInstagramUrl(),
                profile.getTiktokUrl(),
                profile.getSnapchatUrl(),
                profile.getImageUrl(),
                profile.getWhatsappUrl());
    }
}
