package com.ikal.ops.menu.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.integration.PrivateObjectContentReader;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.menu.dto.PublicMenuItemResponse;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Safely projects the private image currently attached to a public menu item. */
@Service
public class PublicMenuItemImageService {
    private static final long MAXIMUM_MENU_IMAGE_BYTES = 1024L * 1024L;

    private final MenuPublicQueryService publicQueries;
    private final FileAssetRepository files;
    private final Optional<PrivateObjectContentReader> contentReader;

    public PublicMenuItemImageService(
            MenuPublicQueryService publicQueries,
            FileAssetRepository files,
            Optional<PrivateObjectContentReader> contentReader) {
        this.publicQueries = Objects.requireNonNull(publicQueries);
        this.files = Objects.requireNonNull(files);
        this.contentReader = Objects.requireNonNull(contentReader);
    }

    @Transactional(readOnly = true)
    public MenuItemImageContent content(UUID menuItemId) {
        PublicMenuItemResponse item = publicQueries.getMenuItem(menuItemId, "en").item();
        UUID fileId = uploadedFileId(item.imageFileId());
        FileAsset file = files.findAccessibleById(fileId)
                .filter(asset -> asset.getPurpose() == FilePurpose.MENU_IMAGE)
                .filter(FileAsset::hasPassedVirusScan)
                .orElseThrow(() -> notFound());
        byte[] bytes = contentReader.orElseThrow(() ->
                        new IllegalStateException("private object content reader is not configured"))
                .readPrivate(file.getStorageKey(), MAXIMUM_MENU_IMAGE_BYTES);
        return new MenuItemImageContent(file.getContentType(), bytes);
    }

    private static UUID uploadedFileId(String imageFileId) {
        try {
            return UUID.fromString(imageFileId);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw notFound();
        }
    }

    private static NotFoundOrAccessDeniedException notFound() {
        return NotFoundOrAccessDeniedException.forResource("menu_item_image");
    }

    public record MenuItemImageContent(String contentType, byte[] bytes) {
        public MenuItemImageContent {
            Objects.requireNonNull(contentType);
            bytes = Objects.requireNonNull(bytes).clone();
        }

        @Override
        public byte[] bytes() {
            return bytes.clone();
        }
    }
}
