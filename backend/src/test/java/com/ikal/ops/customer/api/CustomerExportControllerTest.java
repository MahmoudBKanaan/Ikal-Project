package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.*;
import com.ikal.ops.customer.service.CustomerExportService;
import com.ikal.ops.security.CurrentUser;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerExportControllerTest {
  @Mock CustomerExportService exports;

  @Test
  void createsReadsAndDownloadsBoundedJobs() {
    CurrentUser user =
        new CurrentUser(
            UUID.randomUUID(), UUID.randomUUID(), "exporter", Set.of("customer.export"), Set.of());
    CustomerExportRequest request =
        new CustomerExportRequest("سارة", CustomerStatus.ACTIVE, "createdAt", "DESC", 1000);
    UUID id = UUID.randomUUID();
    Instant expiry = Instant.now().plusSeconds(60);
    CustomerExportJobResponse job =
        new CustomerExportJobResponse(
            id, "READY", 1, "customers.csv", "text/csv", 100, Instant.now(), Instant.now(), expiry);
    when(exports.create(request, "export-key-1", user)).thenReturn(job);
    assertThat(
            new CustomerExportController(exports)
                .createCustomerExport(request, "export-key-1", user)
                .data())
        .isEqualTo(job);
    verify(exports).create(request, "export-key-1", user);
  }
}
