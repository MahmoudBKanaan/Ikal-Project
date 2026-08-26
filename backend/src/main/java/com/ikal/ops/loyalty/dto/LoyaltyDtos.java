package com.ikal.ops.loyalty.dto;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class LoyaltyDtos {
    private LoyaltyDtos() {}

    public record RuleWriteRequest(
            UUID brandId,
            UUID salesChannelId,
            @NotBlank @Pattern(regexp = "[A-Z0-9_-]{3,80}") String code,
            @NotBlank @Size(max = 255) String nameEn,
            @NotBlank @Size(max = 255) String nameAr,
            @NotBlank @Pattern(regexp = "EARN|REDEEM|EXPIRY") String ruleType,
            @Digits(integer = 15, fraction = 4)
            @Schema(type = "string", pattern = "^[0-9]+(?:\\.[0-9]{1,4})?$")
            BigDecimal pointsPerSar,
            @Digits(integer = 15, fraction = 4)
            @Schema(type = "string", pattern = "^[0-9]+(?:\\.[0-9]{1,4})?$")
            BigDecimal sarPerPoint,
            @Min(0) Long minimumPoints,
            @Positive Integer expiryDays,
            @NotBlank @Pattern(regexp = "IKAL_COMPANY|BRAND|SALES_CHANNEL") String scopeType,
            UUID scopeId,
            @NotNull Instant validFrom,
            Instant validTo,
            Long version) {}

    public record RuleResponse(
            UUID id, UUID brandId, UUID salesChannelId, String code, int ruleVersion,
            String nameEn, String nameAr, String ruleType, String pointsPerSar,
            String sarPerPoint, long minimumPoints, Integer expiryDays, String scopeType,
            UUID scopeId, Instant validFrom, Instant validTo, String status, long version) {}

    public record TierWriteRequest(
            @NotBlank @Pattern(regexp = "[A-Z0-9_-]{2,80}") String code,
            @NotBlank @Size(max = 255) String nameEn,
            @NotBlank @Size(max = 255) String nameAr,
            @NotNull @Min(0) Long thresholdPoints,
            @NotNull JsonNode benefits,
            @NotNull Long version) {}

    public record TierCreateRequest(
            @NotBlank @Pattern(regexp = "[A-Z0-9_-]{2,80}") String code,
            @NotBlank @Size(max = 255) String nameEn,
            @NotBlank @Size(max = 255) String nameAr,
            @NotNull @Min(0) Long thresholdPoints,
            @NotNull JsonNode benefits) {}

    public record TierResponse(
            UUID id, String code, String nameEn, String nameAr, long thresholdPoints,
            JsonNode benefits, String status, long version) {}

    public record TransitionRequest(
            @NotNull Long version,
            @NotBlank @Size(max = 500) String reason) {}

    public record PointsAdjustmentRequest(
            @NotNull Long points,
            @NotBlank @Pattern(regexp = "MANUAL_ADJUSTMENT|REFUND") String transactionType,
            @NotBlank @Size(max = 40) String sourceType,
            @NotBlank @Size(max = 120) String sourceId,
            @NotBlank @Size(max = 500) String reason,
            @NotBlank @Size(max = 120) String auditReference,
            @NotBlank @Pattern(regexp = "CONFIRM") String confirmation,
            Instant expiresAt) {}

    public record PointsEventRequest(
            @NotNull @Positive Long points,
            @NotBlank @Size(max = 40) String sourceType,
            @NotBlank @Size(max = 120) String sourceId,
            @NotBlank @Size(max = 500) String reason,
            @NotBlank @Size(max = 120) String auditReference,
            Instant expiresAt) {}

    public record WalletAdjustmentRequest(
            @NotNull @Digits(integer = 15, fraction = 4)
            @Schema(type = "string", pattern = "^-?[0-9]+(?:\\.[0-9]{1,4})?$")
            BigDecimal amount,
            @NotBlank @Pattern(regexp = "MANUAL_ADJUSTMENT|REFUND") String transactionType,
            @NotBlank @Size(max = 40) String sourceType,
            @NotBlank @Size(max = 120) String sourceId,
            @NotBlank @Size(max = 500) String reason,
            @NotBlank @Size(max = 120) String auditReference,
            @NotBlank @Pattern(regexp = "CONFIRM") String confirmation) {}

    public record WalletEventRequest(
            @NotNull @Digits(integer = 15, fraction = 4) @Positive
            @Schema(type = "string", pattern = "^[0-9]+(?:\\.[0-9]{1,4})?$")
            BigDecimal amount,
            @NotBlank @Size(max = 40) String sourceType,
            @NotBlank @Size(max = 120) String sourceId,
            @NotBlank @Size(max = 500) String reason,
            @NotBlank @Size(max = 120) String auditReference) {}

    public record LoyaltyLedgerEntry(
            UUID id, String transactionType, long points, String sourceType, String sourceId,
            String reason, String auditReference, Instant expiresAt, Instant occurredAt) {}

    public record WalletLedgerEntry(
            UUID id, String transactionType, String amount, String currency,
            String sourceType, String sourceId, String reason, String auditReference,
            Instant occurredAt) {}

    public record LoyaltyAccountResponse(
            UUID accountId, UUID customerId, long pointsBalance, long lifetimePointsEarned,
            long lifetimePointsRedeemed, TierResponse tier, Long nextTierPoints,
            boolean reconciled, List<LoyaltyLedgerEntry> ledger) {}

    public record WalletAccountResponse(
            UUID accountId, UUID customerId, String currency, String balance,
            boolean reconciled, List<WalletLedgerEntry> ledger) {}

    public record ReconciliationResponse(
            UUID customerId, long loyaltyLedgerBalance, long loyaltyStoredBalance,
            boolean loyaltyReconciled, String walletLedgerBalance,
            boolean walletReconciled, Instant checkedAt) {}

    public record LoyaltyCustomerOption(
            UUID id, String displayName, String maskedPhone, String status) {}
}
