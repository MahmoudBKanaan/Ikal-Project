package com.ikal.ops.menu.service;

import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.integration.PrivateObjectContentReader;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.repository.MenuCategoryRepository;
import com.ikal.ops.menu.repository.MenuRepository;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Streams a scanned WebP icon only while its category remains publicly active. */
@Service
public class PublicMenuCategoryIconService {
    private static final long MAXIMUM_CATEGORY_ICON_BYTES = 1024L * 1024L;

    private final MenuCategoryRepository categories;
    private final MenuRepository menus;
    private final BrandRepository brands;
    private final FileAssetRepository files;
    private final Optional<PrivateObjectContentReader> contentReader;

    public PublicMenuCategoryIconService(
            MenuCategoryRepository categories,
            MenuRepository menus,
            BrandRepository brands,
            FileAssetRepository files,
            Optional<PrivateObjectContentReader> contentReader) {
        this.categories = Objects.requireNonNull(categories);
        this.menus = Objects.requireNonNull(menus);
        this.brands = Objects.requireNonNull(brands);
        this.files = Objects.requireNonNull(files);
        this.contentReader = Objects.requireNonNull(contentReader);
    }

    @Transactional(readOnly = true)
    public CategoryIconContent content(UUID categoryId) {
        MenuCategory category = categories.findAccessibleById(categoryId)
                .filter(entry -> entry.getStatus() == MenuCategoryStatus.ACTIVE)
                .orElseThrow(PublicMenuCategoryIconService::notFound);
        var menu = menus.findAccessibleById(category.getMenuId())
                .filter(entry -> entry.getStatus() == MenuStatus.ACTIVE)
                .orElseThrow(PublicMenuCategoryIconService::notFound);
        var brand = brands.findAccessibleById(menu.getBrandId())
                .filter(entry -> entry.getStatus() == BrandStatus.ACTIVE)
                .orElseThrow(PublicMenuCategoryIconService::notFound);
        UUID fileId = uploadedFileId(category.getIconFileId());
        FileAsset file = files.findAccessibleById(fileId)
                .filter(asset -> asset.getPurpose() == FilePurpose.CATEGORY_ICON)
                .filter(asset -> brand.getIkalCompanyId().equals(asset.getIkalCompanyId()))
                .filter(asset -> asset.getBrandId() == null
                        || brand.getId().equals(asset.getBrandId()))
                .filter(asset -> "image/webp".equals(asset.getContentType()))
                .filter(FileAsset::hasPassedVirusScan)
                .orElseThrow(PublicMenuCategoryIconService::notFound);
        byte[] bytes = contentReader.orElseThrow(() ->
                        new IllegalStateException("private object content reader is not configured"))
                .readPrivate(file.getStorageKey(), MAXIMUM_CATEGORY_ICON_BYTES);
        return new CategoryIconContent(file.getContentType(), bytes);
    }

    private static UUID uploadedFileId(String iconFileId) {
        try {
            return UUID.fromString(iconFileId);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw notFound();
        }
    }

    private static NotFoundOrAccessDeniedException notFound() {
        return NotFoundOrAccessDeniedException.forResource("menu_category_icon");
    }

    public record CategoryIconContent(String contentType, byte[] bytes) {
        public CategoryIconContent {
            Objects.requireNonNull(contentType);
            bytes = Objects.requireNonNull(bytes).clone();
        }

        @Override
        public byte[] bytes() {
            return bytes.clone();
        }
    }
}
