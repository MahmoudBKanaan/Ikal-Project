package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

import com.ikal.ops.analytics.repository.ReportExportRepository;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import com.ikal.ops.customer.dto.CustomerExportRequest;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.integration.PrivateObjectStorage;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.service.SignedDownloadService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultCustomerExportServiceTest {
  @Mock CustomerRepository customers;
  @Mock ReportExportRepository exports;
  @Mock FileAssetRepository files;
  @Mock PrivateObjectStorage storage;
  @Mock SignedDownloadService downloads;
  @Mock CustomerManagementPermissionPolicy permissions;
  @Mock PhoneOrderNumberNormalizationService numbers;
  @Mock AuditService audit;

  @Test
  void requiresPermissionAndRejectsUnrestrictedExport() {
    CurrentUser user =
        new CurrentUser(
            UUID.randomUUID(), UUID.randomUUID(), "exporter", Set.of("customer.export"), Set.of());
    var service =
        new DefaultCustomerExportService(
            customers,
            exports,
            files,
            storage,
            downloads,
            permissions,
            numbers,
            audit,
            Clock.systemUTC());
    assertThatThrownBy(
            () ->
                service.create(
                    new CustomerExportRequest(null, null, "createdAt", "DESC", 100),
                    "export-key-1",
                    user))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("bounded");
    verify(permissions).requireExport(user);
  }
}
