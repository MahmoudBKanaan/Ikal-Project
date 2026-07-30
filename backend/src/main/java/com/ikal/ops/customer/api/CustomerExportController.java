package com.ikal.ops.customer.api;

import com.ikal.ops.customer.dto.CustomerExportResult;
import com.ikal.ops.customer.service.CustomerExportService;
import com.ikal.ops.security.CurrentUser;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers/export")
public class CustomerExportController {
    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final CustomerExportService exportService;

    public CustomerExportController(CustomerExportService exportService) {
        this.exportService = Objects.requireNonNull(exportService, "exportService is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('crm.customer.export')")
    public ResponseEntity<byte[]> export(CurrentUser currentUser) {
        CustomerExportResult result = exportService.exportCsv(currentUser);
        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(result.filename()).build().toString())
                .header("X-Export-Id", result.exportId().toString())
                .body(result.content());
    }
}
