package com.ikal.ops.brand.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record UpsertBrandContactRequest(
        @Size(max = 16) @Pattern(regexp = ".*\\S.*") String phone,
        @Size(max = 254) @Pattern(regexp = ".*\\S.*") String email,
        @Size(max = 1024) @Pattern(regexp = ".*\\S.*") String googleMapsUrl,
        @Size(max = 1024) @Pattern(regexp = ".*\\S.*") String instagramUrl,
        @Size(max = 1024) @Pattern(regexp = ".*\\S.*") String tiktokUrl,
        @Size(max = 1024) @Pattern(regexp = ".*\\S.*") String snapchatUrl,
        @Size(max = 1024) @Pattern(regexp = ".*\\S.*") String imageUrl,
        @Size(max = 1024) @Pattern(regexp = ".*\\S.*") String whatsappUrl
) {
    public UpsertBrandContactRequest(
            String phone,
            String email,
            String googleMapsUrl,
            String instagramUrl,
            String tiktokUrl,
            String snapchatUrl) {
        this(phone, email, googleMapsUrl, instagramUrl, tiktokUrl, snapchatUrl, null, null);
    }
}
