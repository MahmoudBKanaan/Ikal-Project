package com.ikal.ops.recruitment.domain;

import com.ikal.ops.file.domain.FileScanStatus;

/**
 * Queue-safe CV scan indicator. Infected files are reported as {@link #REJECTED} so list consumers
 * never receive malware-provider detail.
 */
public enum ApplicationCvScanState {
  NONE,
  PENDING,
  CLEAN,
  REJECTED,
  FAILED;

  public static ApplicationCvScanState fromFile(FileScanStatus status) {
    if (status == null) {
      return null;
    }
    return switch (status) {
      case PENDING -> PENDING;
      case CLEAN -> CLEAN;
      case INFECTED -> REJECTED;
      case FAILED -> FAILED;
    };
  }

  public FileScanStatus toFileScanStatus() {
    return switch (this) {
      case NONE -> null;
      case PENDING -> FileScanStatus.PENDING;
      case CLEAN -> FileScanStatus.CLEAN;
      case REJECTED -> FileScanStatus.INFECTED;
      case FAILED -> FileScanStatus.FAILED;
    };
  }
}
