package com.ikal.ops.menu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.integration.PrivateObjectContentReader;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.PublicMenuItemResponse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PublicMenuItemImageServiceTest {
    private final MenuPublicQueryService publicQueries = mock(MenuPublicQueryService.class);
    private final FileAssetRepository files = mock(FileAssetRepository.class);
    private final PrivateObjectContentReader contentReader = mock(PrivateObjectContentReader.class);
    private final PublicMenuItemImageService service = new PublicMenuItemImageService(
            publicQueries, files, Optional.of(contentReader));

    @Test
    void servesOnlyTheCleanMenuImageCurrentlyReferencedByThePublicItem() {
        UUID itemId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        FileAsset file = mock(FileAsset.class);
        when(publicQueries.getMenuItem(itemId, "en")).thenReturn(detail(itemId, fileId.toString()));
        when(files.findAccessibleById(fileId)).thenReturn(Optional.of(file));
        when(file.getPurpose()).thenReturn(FilePurpose.MENU_IMAGE);
        when(file.hasPassedVirusScan()).thenReturn(true);
        when(file.getStorageKey()).thenReturn("opaque/menu-image");
        when(file.getContentType()).thenReturn("image/webp");
        when(contentReader.readPrivate("opaque/menu-image", 1024L * 1024L))
                .thenReturn(new byte[] {1, 2, 3});

        var content = service.content(itemId);

        assertThat(content.contentType()).isEqualTo("image/webp");
        assertThat(content.bytes()).containsExactly(1, 2, 3);
        verify(contentReader).readPrivate("opaque/menu-image", 1024L * 1024L);
    }

    @Test
    void refusesASeedPathBecauseItIsNotAnUploadedPrivateObject() {
        UUID itemId = UUID.randomUUID();
        when(publicQueries.getMenuItem(itemId, "en"))
                .thenReturn(detail(itemId, "/catalog/v1/luqma/images/01.webp"));

        assertThatThrownBy(() -> service.content(itemId))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    @Test
    void refusesAnUploadedFileThatIsNotCleanAndActive() {
        UUID itemId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        FileAsset file = mock(FileAsset.class);
        when(publicQueries.getMenuItem(itemId, "en")).thenReturn(detail(itemId, fileId.toString()));
        when(files.findAccessibleById(fileId)).thenReturn(Optional.of(file));
        when(file.getPurpose()).thenReturn(FilePurpose.MENU_IMAGE);
        when(file.hasPassedVirusScan()).thenReturn(false);

        assertThatThrownBy(() -> service.content(itemId))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    private static PublicMenuItemDetailResponse detail(UUID itemId, String imageFileId) {
        return new PublicMenuItemDetailResponse(
                new PublicMenuItemResponse(
                        itemId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        "Item", "عنصر", "Item", "Description", "وصف", "Description",
                        imageFileId, null, 10, null),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }
}
