package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.dto.CustomerExportResult;
import com.ikal.ops.customer.service.CustomerExportService;
import com.ikal.ops.security.CurrentUser;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerExportControllerTest {
    @Mock private CustomerExportService exportService;

    @Test
    void returnsAuditedCsvAsAttachment() throws Exception {
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "exporter",
                Set.of("crm.customer.export"), Set.of());
        UUID exportId = UUID.randomUUID();
        byte[] content = "id,full_name\r\n".getBytes(StandardCharsets.UTF_8);
        when(exportService.exportCsv(user)).thenReturn(new CustomerExportResult(
                exportId, "customers-20260714.csv", content, 0));

        ResponseEntity<byte[]> response = new CustomerExportController(exportService).export(user);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("text/csv;charset=UTF-8");
        assertThat(response.getHeaders().getContentDisposition().isAttachment()).isTrue();
        assertThat(response.getHeaders().getFirst("X-Export-Id")).isEqualTo(exportId.toString());
        assertThat(response.getBody()).isEqualTo(content);
        verify(exportService).exportCsv(user);

        PreAuthorize permission = CustomerExportController.class
                .getDeclaredMethod("export", CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(permission.value()).isEqualTo("hasAuthority('crm.customer.export')");
    }
}
