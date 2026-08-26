package com.ikal.ops.dev.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DevControlDtos {
    private DevControlDtos() {}

    public record ResetResponse(String seedVersion, long resetGeneration,
            int clearedProviderFaults, long clockOffsetSeconds, Instant resetAt) {}
    public record SeedAlias(String email, String userType, List<String> roles) {}
    public record SeedManifestResponse(String seedVersion, long resetGeneration,
            Instant generatedAt, List<SeedAlias> aliases, List<String> brandCodes,
            List<String> excludedSecretFields) {}
    public record MessageFailureRequest(@Size(max = 200) String reason) {}
    public record OutboxRunResponse(int inspected, int published, int failed,
            int deadLettered, Instant runAt) {}
    public record TimeAdvanceRequest(@Min(1) @Max(31_536_000) long seconds) {}
    public record TimeAdvanceResponse(long offsetSeconds, Instant currentTime) {}
    public enum FaultMode { FAIL, TIMEOUT, DEAD_LETTER }
    public record ProviderFaultRequest(
            @NotBlank @Pattern(regexp = "[A-Za-z][A-Za-z0-9_.:-]{0,119}") String provider,
            @Pattern(regexp = "[A-Za-z][A-Za-z0-9_.:-]{0,159}") String operation,
            @NotNull FaultMode mode,
            @Min(1) Integer remainingCalls,
            @NotBlank @Size(max = 200) String reason) {}
    public record ProviderFaultResponse(UUID id, String provider, String operation,
            FaultMode mode, Integer remainingCalls, String reason, boolean active, Instant createdAt) {}
    public record ClearFaultsResponse(int cleared) {}
    public enum SecurityEventScenario { PERMISSION_PROBE, RATE_LIMIT_ABUSE, REVOKED_SESSION_USE }
    public record SecurityEventGenerationRequest(@NotNull SecurityEventScenario scenario) {}
    public record SecurityEventGenerationResponse(UUID id, SecurityEventScenario scenario,
            String eventType, String riskLevel, Instant createdAt) {}
}
