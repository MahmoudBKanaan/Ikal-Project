package com.ikal.ops.complaint.dto;

import com.ikal.ops.complaint.domain.ComplaintAttachment;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import com.ikal.ops.file.dto.SignedUploadUrl;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.util.UUID;

public final class ComplaintAttachmentDtos {
    private ComplaintAttachmentDtos() {}

    public record UploadRequest(@NotBlank String originalFilename,
                                @NotBlank String contentType,
                                @Positive long sizeBytes) {}
    public record UploadGrant(UUID uploadRequestId, String safeDisplayFilename,
                              SignedUploadUrl upload) {}
    public record UploadResult(UUID fileAssetId, String safeDisplayFilename) {}
    public record AttachRequest(@NotNull UUID fileAssetId) {}
    public record AttachmentResponse(UUID id, UUID fileAssetId, String filename,
                                     String contentType, long sizeBytes, Instant createdAt,
                                     FileScanStatus scanStatus, FileStatus fileStatus,
                                     boolean downloadable) {
        public static AttachmentResponse from(ComplaintAttachment link, FileAsset file) {
            return new AttachmentResponse(
                    link.getId(), file.getId(), file.getSafeDisplayFilename(),
                    file.getContentType(), file.getSizeBytes(), link.getCreatedAt(),
                    file.getScanStatus(), file.getStatus(), file.hasPassedVirusScan());
        }
    }
}
