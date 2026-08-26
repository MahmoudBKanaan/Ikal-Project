package com.ikal.ops.content.service;

import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.HeroImage;
import com.ikal.ops.content.dto.HeroImageDtos.PublicResponse;
import com.ikal.ops.content.repository.HeroImageRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.integration.PrivateObjectContentReader;
import com.ikal.ops.file.repository.FileAssetRepository;
import java.util.List;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicHeroImageService {
    private static final long MAXIMUM_IMAGE_BYTES = 10L * 1024L * 1024L;

    private final BrandRepository brands;
    private final HeroImageRepository images;
    private final FileAssetRepository files;
    private final Optional<PrivateObjectContentReader> contentReader;

    public PublicHeroImageService(BrandRepository brands, HeroImageRepository images,
            FileAssetRepository files, Optional<PrivateObjectContentReader> contentReader) {
        this.brands = Objects.requireNonNull(brands);
        this.images = Objects.requireNonNull(images);
        this.files = Objects.requireNonNull(files);
        this.contentReader = Objects.requireNonNull(contentReader);
    }

    @Transactional(readOnly = true)
    public List<PublicResponse> list(String brandCode, String locale) {
        UUID brandId = brands.findPublicActiveByBrandCode(brandCode)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"))
                .getId();
        Set<String> emittedSources = new HashSet<>();
        return images.findAllByBrandIdAndDeletedAtIsNullOrderBySortOrderAsc(brandId).stream()
                .filter(image -> emittedSources.add(sourceKey(image)))
                .map(image -> PublicResponse.from(image, locale))
                .toList();
    }

    private static String sourceKey(HeroImage image) {
        return image.getSeededSourcePath() != null
                ? "seed:" + image.getSeededSourcePath()
                : "file:" + image.getFileAssetId();
    }

    @Transactional(readOnly = true)
    public HeroImageContent content(UUID id) {
        HeroImage image = images.findByIdAndDeletedAtIsNull(id)
                .filter(value -> value.getFileAssetId() != null)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("hero_image"));
        FileAsset file = files.findAccessibleById(image.getFileAssetId())
                .filter(FileAsset::hasPassedVirusScan)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("hero_image"));
        byte[] bytes = contentReader.orElseThrow(() ->
                        new IllegalStateException("private object content reader is not configured"))
                .readPrivate(file.getStorageKey(), MAXIMUM_IMAGE_BYTES);
        return new HeroImageContent(file.getContentType(), bytes);
    }

    public record HeroImageContent(String contentType, byte[] bytes) {
        public HeroImageContent {
            Objects.requireNonNull(contentType);
            bytes = Objects.requireNonNull(bytes).clone();
        }
        @Override public byte[] bytes() { return bytes.clone(); }
    }
}
