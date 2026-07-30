package com.ikal.ops.file.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

@Tag("unit")
class FileAssetMapperTest {
    private final FileAssetMapper mapper = Mappers.getMapper(FileAssetMapper.class);

    @Test
    void mapsSafeFileMetadataAndCollectionsWithoutStorageDetails() throws Exception {
        UUID id = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID uploadedBy = UUID.randomUUID();
        FileAsset asset = new FileAsset(companyId, legalEntityId, null,
                "employee-document.pdf", "employee-document.pdf",
                OpaqueStorageKey.generate(), "application/pdf", 2048,
                FilePurpose.EMPLOYEE_DOCUMENT, uploadedBy);
        asset.markVirusScanPassed();
        setId(asset, id);

        var response = mapper.toResponse(asset);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(response.brandId()).isNull();
        assertThat(response.safeDisplayFilename()).isEqualTo("employee-document.pdf");
        assertThat(response.contentType()).isEqualTo("application/pdf");
        assertThat(response.sizeBytes()).isEqualTo(2048);
        assertThat(response.purpose()).isEqualTo(FilePurpose.EMPLOYEE_DOCUMENT);
        assertThat(response.scanStatus()).isEqualTo(FileScanStatus.CLEAN);
        assertThat(response.status()).isEqualTo(FileStatus.ACTIVE);
        assertThat(response.uploadedBy()).isEqualTo(uploadedBy);
        assertThat(response.uploadedAt()).isEqualTo(asset.getUploadedAt());
        assertThat(mapper.toResponses(List.of(asset))).containsExactly(response);
        assertThat(response.getClass().getRecordComponents())
                .extracting(component -> component.getName())
                .doesNotContain("storageKey", "originalFilename", "downloadUrl", "content");
    }

    private static void setId(FileAsset asset, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(asset, id);
    }
}
