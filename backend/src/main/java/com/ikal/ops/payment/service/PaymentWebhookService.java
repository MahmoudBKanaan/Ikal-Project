package com.ikal.ops.payment.service;

import com.ikal.ops.payment.dto.PaymentWebhookResult;
import com.ikal.ops.payment.integration.ProviderWebhookRequest;

public interface PaymentWebhookService {
    PaymentWebhookResult handlePaymentWebhook(
            String providerCode, ProviderWebhookRequest request);
}
