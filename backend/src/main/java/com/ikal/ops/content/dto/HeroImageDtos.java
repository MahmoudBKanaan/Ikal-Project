package com.ikal.ops.content.dto;

import com.ikal.ops.content.domain.HeroImage;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class HeroImageDtos {
    private HeroImageDtos() {
    }

    public record CreateRequest(
            @NotNull UUID brandId,
            @NotNull UUID fileAssetId,
            @NotBlank @Size(max = 255) String altTextEn,
            @NotBlank @Size(max = 255) String altTextAr) {
    }

    public record ReorderRequest(
            @NotNull UUID brandId,
            @NotEmpty @Size(min = 1, max = 10) List<@NotNull UUID> imageIds) {
    }

    public record ManagementResponse(
            UUID id,
            UUID brandId,
            UUID fileAssetId,
            String imageUrl,
            String altTextEn,
            String altTextAr,
            int sortOrder,
            int pixelWidth,
            int pixelHeight) {
        public static ManagementResponse from(HeroImage image) {
            return new ManagementResponse(
                    image.getId(), image.getBrandId(), image.getFileAssetId(), HeroImageDtos.imageUrl(image),
                    image.getAltTextEn(), image.getAltTextAr(), image.getSortOrder(),
                    image.getPixelWidth(), image.getPixelHeight());
        }
    }

    public record PublicResponse(
            UUID id,
            String imageUrl,
            String altText,
            int sortOrder,
            int pixelWidth,
            int pixelHeight) {
        public static PublicResponse from(HeroImage image, String locale) {
            String altText = "ar".equalsIgnoreCase(locale)
                    ? image.getAltTextAr() : image.getAltTextEn();
            return new PublicResponse(image.getId(), HeroImageDtos.imageUrl(image), altText,
                    image.getSortOrder(), image.getPixelWidth(), image.getPixelHeight());
        }
    }

    private static String imageUrl(HeroImage image) {
        return image.getSeededSourcePath() != null
                ? image.getSeededSourcePath()
                : "/api/v1/public/hero-images/" + image.getId() + "/content";
    }
}
