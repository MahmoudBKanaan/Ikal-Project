package com.ikal.ops.payment.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.payment.dto.PaymentWebhookResult;
import com.ikal.ops.payment.integration.ProviderWebhookRequest;
import com.ikal.ops.payment.service.PaymentWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Signature-authenticated provider transport. Raw body and headers are never persisted. */
@RestController
@RequestMapping("/api/v1/webhooks/payments")
public class PaymentWebhookController {
    private final PaymentWebhookService webhooks;

    public PaymentWebhookController(PaymentWebhookService webhooks) {
        this.webhooks = Objects.requireNonNull(webhooks);
    }

    @PostMapping("/{provider}")
    @Operation(operationId = "receivePaymentProviderWebhook")
    public ApiResponse<PaymentWebhookResult> receivePaymentProviderWebhook(
            @PathVariable String provider,
            @RequestHeader HttpHeaders headers,
            @RequestBody byte[] body) {
        Map<String, String> firstHeaders = new LinkedHashMap<>();
        headers.forEach((name, values) -> {
            if (!values.isEmpty()) firstHeaders.put(name, values.get(0));
        });
        return ApiResponse.success(webhooks.handlePaymentWebhook(
                provider, new ProviderWebhookRequest(body, firstHeaders)));
    }
}
