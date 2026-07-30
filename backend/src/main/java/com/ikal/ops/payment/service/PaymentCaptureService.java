package com.ikal.ops.payment.service;

import com.ikal.ops.payment.dto.PaymentVerificationResult;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface PaymentCaptureService {
    PaymentVerificationResult markPaymentCaptured(UUID paymentId, CurrentUser user);
}
