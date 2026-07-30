package com.ikal.ops.customer.dto;

import java.util.UUID;

public record CustomerExportResult(
        UUID exportId,
        String filename,
        byte[] content,
        long recordCount) {

    public CustomerExportResult {
        content = content == null ? new byte[0] : content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }
}
