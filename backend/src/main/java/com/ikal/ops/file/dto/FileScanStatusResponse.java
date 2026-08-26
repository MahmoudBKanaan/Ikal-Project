package com.ikal.ops.file.dto;
import com.ikal.ops.file.domain.*;
import java.util.UUID;
public record FileScanStatusResponse(UUID fileId,FileScanStatus scanStatus,FileStatus status,
        boolean downloadable) {
    public static FileScanStatusResponse from(FileAsset file) {
        return new FileScanStatusResponse(file.getId(),file.getScanStatus(),file.getStatus(),
                file.hasPassedVirusScan());
    }
}
