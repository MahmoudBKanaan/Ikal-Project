package com.ikal.ops.zatca.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.zatca.dto.ZatcaSimulatorResultRequest;
import com.ikal.ops.zatca.dto.ZatcaSubmissionResponse;
import com.ikal.ops.zatca.service.ZatcaSimulatorService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile({"dev", "local"})
@RequestMapping("/api/v1/dev/zatca-simulator")
public class DevZatcaSimulatorController {
    private final ZatcaSimulatorService simulator;
    public DevZatcaSimulatorController(ZatcaSimulatorService simulator) { this.simulator = simulator; }

    @PostMapping("/results")
    @PreAuthorize("hasAuthority('zatca.manage')")
    @Operation(operationId = "injectZatcaSimulatorResult")
    public ApiResponse<ZatcaSubmissionResponse> result(CurrentUser user,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody ZatcaSimulatorResultRequest request) {
        return ApiResponse.success(simulator.applySimulatorResult(
                request.submissionId(), request.outcome(), user));
    }
}
