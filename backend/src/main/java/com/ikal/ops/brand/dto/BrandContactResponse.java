package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandContactProfile;
import java.time.Instant;
import java.util.UUID;

public record BrandContactResponse(
        UUID id,
        UUID brandId,
        String brandCode,
        String phone,
        String email,
        String googleMapsUrl,
        String instagramUrl,
        String tiktokUrl,
        String snapchatUrl,
        String imageUrl,
        String whatsappUrl,
        Instant updatedAt,
        Long version
) {

    public BrandContactResponse(
            UUID id,
            UUID brandId,
            String brandCode,
            String phone,
            String email,
            String googleMapsUrl,
            String instagramUrl,
            String tiktokUrl,
            String snapchatUrl,
            Instant updatedAt,
            Long version) {
        this(id, brandId, brandCode, phone, email, googleMapsUrl, instagramUrl,
                tiktokUrl, snapchatUrl, null, null, updatedAt, version);
    }

    public static BrandContactResponse empty(Brand brand) {
        return new BrandContactResponse(
                null,
                brand.getId(),
                brand.getBrandCode(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null);
    }

    public static BrandContactResponse from(Brand brand, BrandContactProfile profile) {
        return new BrandContactResponse(
                profile.getId(),
                profile.getBrandId(),
                brand.getBrandCode(),
                profile.getPhone(),
                profile.getEmail(),
                profile.getGoogleMapsUrl(),
                profile.getInstagramUrl(),
                profile.getTiktokUrl(),
                profile.getSnapchatUrl(),
                profile.getImageUrl(),
                profile.getWhatsappUrl(),
                profile.getUpdatedAt(),
                profile.getVersion());
    }
}
