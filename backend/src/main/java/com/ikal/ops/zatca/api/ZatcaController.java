package com.ikal.ops.zatca.api;

import com.ikal.ops.accounting.domain.CustomerInvoice;
import com.ikal.ops.accounting.dto.CustomerReceiptResponse;
import com.ikal.ops.accounting.service.CustomerReceiptService;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.zatca.dto.ZatcaProfileResponse;
import com.ikal.ops.zatca.dto.ZatcaSimulatorResultRequest;
import com.ikal.ops.zatca.dto.ZatcaProfileUpdateRequest;
import com.ikal.ops.zatca.dto.ZatcaSubmissionResponse;
import com.ikal.ops.zatca.service.ZatcaSimulatorService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;
import io.swagger.v3.oas.annotations.Operation;

@RestController
@RequestMapping("/api/v1")
public class ZatcaController {
    private final ZatcaSimulatorService zatca;
    private final CustomerReceiptService receipts;

    public ZatcaController(ZatcaSimulatorService zatca, CustomerReceiptService receipts) {
        this.zatca = Objects.requireNonNull(zatca, "zatca is required");
        this.receipts = Objects.requireNonNull(receipts, "receipts is required");
    }

    @GetMapping("/zatca/profiles")
    @PreAuthorize("hasAuthority('zatca.manage')")
    @Operation(operationId = "searchZatcaProfiles")
    public ApiResponse<List<ZatcaProfileResponse>> profiles(CurrentUser user,
            @RequestParam UUID legalEntityId) {
        return ApiResponse.success(zatca.listProfiles(legalEntityId, user));
    }

    @PatchMapping("/zatca/profiles/{id}")
    @PreAuthorize("hasAuthority('zatca.manage')")
    @Operation(operationId = "updateZatcaProfile")
    public ApiResponse<ZatcaProfileResponse> updateProfile(
            CurrentUser user,
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody ZatcaProfileUpdateRequest request) {
        return ApiResponse.success(zatca.updateProfile(id, request, user));
    }

    @GetMapping("/tax/invoices")
    @PreAuthorize("hasAuthority('vat.read')")
    @Operation(operationId = "searchTaxInvoices")
    public ApiResponse<List<CustomerReceiptResponse>> invoices(
            CurrentUser user, @RequestParam UUID legalEntityId) {
        List<CustomerInvoice> invoices = zatca.listInvoices(legalEntityId, user);
        return ApiResponse.success(invoices.stream().map(receipts::toResponse).toList());
    }

    @GetMapping(value = "/tax/invoices/{invoiceId}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyAuthority('zatca.manage','vat.read')")
    public ResponseEntity<byte[]> invoicePdf(CurrentUser user, @PathVariable UUID invoiceId) {
        return binary(
                receipts.pdf(zatca.requireInvoice(invoiceId, user).getOrderId(), user),
                MediaType.APPLICATION_PDF,
                "simplified-tax-invoice.pdf");
    }

    @GetMapping(value = "/tax/invoices/{invoiceId}/xml", produces = MediaType.APPLICATION_XML_VALUE)
    @PreAuthorize("hasAnyAuthority('zatca.manage','vat.read')")
    public ResponseEntity<byte[]> invoiceXml(CurrentUser user, @PathVariable UUID invoiceId) {
        return binary(
                receipts.xml(zatca.requireInvoice(invoiceId, user).getOrderId(), user),
                MediaType.APPLICATION_XML,
                "simplified-tax-invoice.xml");
    }

    @PostMapping("/zatca/invoices/{invoiceId}/validate")
    @PreAuthorize("hasAuthority('zatca.manage')")
    @Operation(operationId = "validateZatcaInvoice")
    public ApiResponse<ZatcaSubmissionResponse> validate(CurrentUser user, @PathVariable UUID invoiceId,
            @RequestHeader("Idempotency-Key") String key) {
        return ApiResponse.success(zatca.validate(invoiceId, user));
    }

    @PostMapping("/zatca/invoices/{invoiceId}/submit")
    @PreAuthorize("hasAuthority('zatca.manage')")
    @Operation(operationId = "submitZatcaInvoice")
    public ApiResponse<ZatcaSubmissionResponse> submit(CurrentUser user, @PathVariable UUID invoiceId,
            @RequestHeader("Idempotency-Key") String key) {
        return ApiResponse.success(zatca.submit(invoiceId, user));
    }

    @GetMapping("/zatca/submissions/{id}")
    @PreAuthorize("hasAuthority('zatca.manage')")
    @Operation(operationId = "getZatcaSubmission")
    public ApiResponse<ZatcaSubmissionResponse> submission(CurrentUser user, @PathVariable UUID id) {
        return ApiResponse.success(zatca.getSubmission(id, user));
    }

    @PostMapping("/zatca/submissions/{id}/retry")
    @PreAuthorize("hasAuthority('zatca.manage')")
    @Operation(operationId = "retryZatcaSubmission")
    public ApiResponse<ZatcaSubmissionResponse> retrySubmission(CurrentUser user,
            @PathVariable UUID id, @RequestHeader("Idempotency-Key") String key) {
        return ApiResponse.success(zatca.retry(id, user));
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
