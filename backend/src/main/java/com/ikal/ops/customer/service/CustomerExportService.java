package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.CustomerExportDownloadResponse;
import com.ikal.ops.customer.dto.CustomerExportJobResponse;
import com.ikal.ops.customer.dto.CustomerExportRequest;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface CustomerExportService {
  CustomerExportJobResponse create(
      CustomerExportRequest request, String idempotencyKey, CurrentUser user);

  CustomerExportJobResponse get(UUID id, CurrentUser user);

  CustomerExportDownloadResponse download(UUID id, CurrentUser user);
}
