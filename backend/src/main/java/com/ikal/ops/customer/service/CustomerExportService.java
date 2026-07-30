package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.CustomerExportResult;
import com.ikal.ops.security.CurrentUser;

public interface CustomerExportService {
    CustomerExportResult exportCsv(CurrentUser user);
}
