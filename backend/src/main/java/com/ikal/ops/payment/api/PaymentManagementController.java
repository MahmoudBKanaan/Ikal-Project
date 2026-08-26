package com.ikal.ops.payment.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.payment.command.ApprovePaymentRefundCommand;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.ManagementPaymentDetail;
import com.ikal.ops.payment.dto.ManagementPaymentRefundResult;
import com.ikal.ops.payment.dto.ManagementPaymentSummary;
import com.ikal.ops.payment.dto.PaymentRefundApprovalResult;
import com.ikal.ops.payment.dto.PaymentSearchQuery;
import com.ikal.ops.payment.dto.PaymentVerificationResult;
import com.ikal.ops.payment.dto.RefundPaymentRequest;
import com.ikal.ops.payment.service.ManagementPaymentService;
import com.ikal.ops.payment.service.PaymentFailureService;
import com.ikal.ops.payment.service.PaymentRefundApprovalService;
import com.ikal.ops.payment.validation.PaymentIdempotencyKey;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentManagementController {
    private final ManagementPaymentService payments;
    private final PaymentFailureService failures;
    private final PaymentRefundApprovalService refunds;

    public PaymentManagementController(ManagementPaymentService payments,
            PaymentFailureService failures, PaymentRefundApprovalService refunds) {
        this.payments = Objects.requireNonNull(payments);
        this.failures = Objects.requireNonNull(failures);
        this.refunds = Objects.requireNonNull(refunds);
    }

    @GetMapping
    @Operation(operationId = "searchManagementPayments")
    @PreAuthorize("hasAuthority('payment.read')")
    public ApiResponse<PageResponse<ManagementPaymentSummary>> searchManagementPayments(
            CurrentUser user,
            @RequestParam(required = false) UUID orderId,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) UUID kitchenId,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) String provider,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success(payments.search(new PaymentSearchQuery(
                orderId, legalEntityId, brandId, outletId, kitchenId, status, provider,
                createdFrom, createdTo, PaginationRequest.of(page, size)), user));
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getManagementPayment")
    @PreAuthorize("hasAuthority('payment.read')")
    public ApiResponse<ManagementPaymentDetail> getManagementPayment(
            @PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(payments.getPayment(id, user));
    }

    @PostMapping("/{id}/verify")
    @Operation(operationId = "verifyManagementPayment")
    @PreAuthorize("hasAuthority('payment.manage')")
    public ApiResponse<PaymentVerificationResult> verifyManagementPayment(
            @PathVariable UUID id, CurrentUser user,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {
        PaymentIdempotencyKey.requireValid(idempotencyKey);
        return ApiResponse.success(payments.verifyPayment(id, user));
    }

    @PostMapping("/{id}/retry")
    @Operation(operationId = "retryManagementPayment")
    @PreAuthorize("hasAuthority('payment.manage')")
    public ApiResponse<ManagementPaymentSummary> retryManagementPayment(
            @PathVariable UUID id, CurrentUser user,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {
        PaymentIdempotencyKey.requireValid(idempotencyKey);
        return ApiResponse.success(payments.retryPayment(id, user));
    }

    @PostMapping("/{id}/mark-failed")
    @Operation(operationId = "markManagementPaymentFailed")
    @PreAuthorize("hasAuthority('payment.manage')")
    public ApiResponse<PaymentVerificationResult> markManagementPaymentFailed(
            @PathVariable UUID id, CurrentUser user,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {
        PaymentIdempotencyKey.requireValid(idempotencyKey);
        return ApiResponse.success(failures.markPaymentFailed(id, user));
    }

    @PostMapping("/{id}/refunds")
    @Operation(operationId = "refundManagementPayment")
    @PreAuthorize("hasAuthority('payment.manage')")
    public ApiResponse<ManagementPaymentRefundResult> refundManagementPayment(
            @PathVariable UUID id, CurrentUser user,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody RefundPaymentRequest request) {
        String key = PaymentIdempotencyKey.requireValid(idempotencyKey);
        PaymentRefundApprovalResult result = refunds.approveRefund(
                new ApprovePaymentRefundCommand(id, request.decimalAmount(), request.reason(), key),
                user);
        return ApiResponse.success(new ManagementPaymentRefundResult(
                result.paymentId(), result.providerRefundId(), result.status(),
                result.refundedAmount().toPlainString(), result.currency()));
    }
}
