package com.ikal.ops.file.dto;

import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import java.util.UUID;

/** PII-safe receipt for a private CV awaiting the mandatory scan workflow. */
public record ApplicantCvFileReceipt(
        UUID fileId,
        FileScanStatus scanStatus,
        FileStatus status) {
}
