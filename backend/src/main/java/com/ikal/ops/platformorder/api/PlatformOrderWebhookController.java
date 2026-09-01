package com.ikal.ops.platformorder.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.platformorder.dto.PlatformOrderDtos.WebhookResult;
import com.ikal.ops.platformorder.service.PlatformOrderWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import java.time.Instant;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/webhooks/platform-orders")
public class PlatformOrderWebhookController {
    private final PlatformOrderWebhookService webhooks;
    public PlatformOrderWebhookController(PlatformOrderWebhookService webhooks) { this.webhooks=webhooks; }

    @PostMapping("/{provider}")
    @Operation(
            operationId = "receivePlatformOrderWebhook",
            responses = @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Standard failure envelope (stable codes: resource.conflict)"))
    public ApiResponse<WebhookResult> receivePlatformOrderWebhook(@PathVariable String provider,
            @RequestHeader("Idempotency-Key") String eventId,
            @RequestHeader("X-Platform-Account") String externalAccountId,
            @RequestHeader("X-Platform-Sequence") long sequence,
            @RequestHeader(value="X-Provider-Occurred-At",required=false) Instant occurredAt,
            @RequestHeader("X-Platform-Signature") String signature,
            @RequestBody byte[] body) {
        return ApiResponse.success(webhooks.receive(provider,eventId,externalAccountId,sequence,
                occurredAt,signature,body));
    }
}
