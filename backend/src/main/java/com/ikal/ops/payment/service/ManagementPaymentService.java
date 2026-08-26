package com.ikal.ops.payment.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.payment.dto.ManagementPaymentDetail;
import com.ikal.ops.payment.dto.ManagementPaymentSummary;
import com.ikal.ops.payment.dto.PaymentSearchQuery;
import com.ikal.ops.payment.dto.PaymentVerificationResult;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface ManagementPaymentService {
    PageResponse<ManagementPaymentSummary> search(PaymentSearchQuery query, CurrentUser user);
    ManagementPaymentDetail getPayment(UUID paymentId, CurrentUser user);
    PaymentVerificationResult verifyPayment(UUID paymentId, CurrentUser user);

    ManagementPaymentSummary retryPayment(UUID paymentId, CurrentUser user);
}
