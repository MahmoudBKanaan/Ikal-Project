package com.ikal.ops.file.service;

import com.ikal.ops.file.dto.SignedUploadUrl;

public record SignedUploadGrant(String storageKey, SignedUploadUrl upload) {
}
