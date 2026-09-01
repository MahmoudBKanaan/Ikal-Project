package com.ikal.ops.customer.api;

import com.ikal.ops.accounting.dto.CustomerReceiptResponse;
import com.ikal.ops.accounting.service.CustomerReceiptService;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Objects;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/orders")
@Tag(name = "Customer receipts", description = "Simplified tax invoice issuance and retrieval")
public class CustomerReceiptController {
    private final CustomerReceiptService receipts;

    public CustomerReceiptController(CustomerReceiptService receipts) {
        this.receipts = Objects.requireNonNull(receipts, "receipts is required");
    }

    @PostMapping("/{orderId}/receipt")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Ensure a simplified tax invoice exists for the owned order",
            responses = @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Standard failure envelope (stable codes: resource.conflict)"))
    public ApiResponse<CustomerReceiptResponse> ensure(
            CurrentUser user,
            @PathVariable UUID orderId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return ApiResponse.success(receipts.ensure(orderId, idempotencyKey, user));
    }

    @GetMapping("/{orderId}/receipt")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerReceiptResponse> get(CurrentUser user, @PathVariable UUID orderId) {
        return ApiResponse.success(receipts.get(orderId, user));
    }

    @GetMapping(value = "/{orderId}/receipt/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> pdf(
            CurrentUser user, @PathVariable UUID orderId, Locale locale) {
        boolean arabic = locale != null && "ar".equalsIgnoreCase(locale.getLanguage());
        String filename = arabic ? "simplified-tax-invoice-ar.pdf" : "simplified-tax-invoice-en.pdf";
        return binary(receipts.pdf(orderId, user, locale), MediaType.APPLICATION_PDF, filename);
    }

    @GetMapping(value = "/{orderId}/receipt/xml", produces = MediaType.APPLICATION_XML_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> xml(CurrentUser user, @PathVariable UUID orderId) {
        return binary(receipts.xml(orderId, user), MediaType.APPLICATION_XML, "simplified-tax-invoice.xml");
    }

    private static ResponseEntity<byte[]> binary(byte[] body, MediaType type, String filename) {
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(body);
    }
}
