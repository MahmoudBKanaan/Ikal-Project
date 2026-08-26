package com.ikal.ops.file.dto;
import com.ikal.ops.file.domain.FileScanStatus;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
public record FileScanResultRequest(@NotNull UUID fileId,@NotNull FileScanStatus outcome,String sha256) {
    public FileScanResultRequest {
        if (fileId == null) throw new IllegalArgumentException("fileId is required");
        if (outcome == null) throw new IllegalArgumentException("outcome is required");
        if(outcome==FileScanStatus.PENDING) throw new IllegalArgumentException("scan outcome must be terminal");
        if(sha256!=null&&!sha256.matches("[0-9a-f]{64}"))
            throw new IllegalArgumentException("sha256 must be a lowercase SHA-256 hash");
    }
}
