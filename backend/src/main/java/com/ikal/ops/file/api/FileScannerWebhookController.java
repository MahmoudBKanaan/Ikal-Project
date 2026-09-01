package com.ikal.ops.file.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.file.dto.FileScanResultRequest;
import com.ikal.ops.file.dto.FileScanStatusResponse;
import com.ikal.ops.file.service.FileLifecycleService;
import com.ikal.ops.file.service.FileScannerWebhookSignatureVerifier;
import io.swagger.v3.oas.annotations.Operation;
import java.io.IOException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/webhooks/files")
public class FileScannerWebhookController {
    private final FileLifecycleService lifecycle;
    private final FileScannerWebhookSignatureVerifier signatures;
    private final ObjectMapper json;

    public FileScannerWebhookController(
            FileLifecycleService lifecycle,
            FileScannerWebhookSignatureVerifier signatures,
            ObjectMapper json) {
        this.lifecycle = lifecycle;
        this.signatures = signatures;
        this.json = json;
    }

    @PostMapping("/scan-results")
    @Operation(
            operationId = "receiveFileScanResultWebhook",
            responses = @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Standard failure envelope (stable codes: resource.conflict)"))
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @io.swagger.v3.oas.annotations.media.Content(
                    schema = @io.swagger.v3.oas.annotations.media.Schema(
                            implementation = FileScanResultRequest.class)))
    public ApiResponse<FileScanStatusResponse> receiveFileScanResultWebhook(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestHeader("X-Scanner-Signature") String signature,
            @RequestBody byte[] body) throws IOException {
        signatures.verify(signature, body);
        FileScanResultRequest request = json.readValue(body, FileScanResultRequest.class);
        return ApiResponse.success(lifecycle.receiveScanResult(request, idempotencyKey));
    }
}
