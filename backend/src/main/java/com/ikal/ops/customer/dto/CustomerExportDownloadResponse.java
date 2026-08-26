package com.ikal.ops.customer.dto;

import java.net.URI;
import java.time.Instant;

public record CustomerExportDownloadResponse(URI downloadUrl, Instant expiresAt, String filename) {}
