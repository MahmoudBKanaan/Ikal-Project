package com.ikal.ops.marketing.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PromotionDtos {
    private PromotionDtos() {}

    public record CampaignWriteRequest(
            @NotNull UUID brandId,
            UUID salesChannelId,
            @NotBlank @Pattern(regexp = "[A-Z0-9_-]{3,80}") String code,
            @NotBlank @Size(max = 255) String titleEn,
            @NotBlank @Size(max = 255) String titleAr,
            @NotBlank String descriptionEn,
            @NotBlank String descriptionAr,
            @NotBlank @Pattern(regexp = "ORDER_DISCOUNT|ITEM_DISCOUNT|FIXED_ITEM_PRICE|FREE_DELIVERY") String promotionType,
            @NotBlank @Pattern(regexp = "PERCENTAGE|FIXED_AMOUNT|FIXED_ITEM_PRICE") String discountType,
            @NotNull @Digits(integer = 15, fraction = 4)
            @Schema(type = "string", pattern = "^[0-9]+(?:\\.[0-9]{1,4})?$") BigDecimal discountValue,
            @NotNull @Digits(integer = 15, fraction = 4) @PositiveOrZero
            @Schema(type = "string", pattern = "^[0-9]+(?:\\.[0-9]{1,4})?$") BigDecimal minimumSubtotal,
            @NotNull @PositiveOrZero Integer priority,
            boolean combinable,
            boolean automaticApply,
            @Size(max = 500) List<@NotNull UUID> menuItemIds,
            @NotBlank @Pattern(regexp = "ALL_CUSTOMERS|AUTHENTICATED|NEW_CUSTOMERS|SEGMENT") String audienceType,
            @Size(max = 80) String audienceSegmentCode,
            @NotNull JsonNode conditions,
            @NotNull JsonNode effectRules,
            @NotNull Instant startsAt,
            Instant endsAt,
            @Positive Integer perCustomerLimit,
            @Positive Integer totalRedemptionLimit,
            Long version) {}

    public record CampaignResponse(
            UUID id, UUID brandId, UUID salesChannelId,
            String salesChannelNameEn, String salesChannelNameAr, String code,
            String titleEn, String titleAr, String descriptionEn, String descriptionAr,
            String promotionType, String discountType, String discountValue,
            String minimumSubtotal, int priority, boolean combinable, boolean automaticApply,
            List<CampaignOption> menuItems,
            String audienceType, String audienceSegmentCode,
            JsonNode conditions, JsonNode effectRules, Instant startsAt, Instant endsAt,
            Integer perCustomerLimit, Integer totalRedemptionLimit, String status,
            Instant publishedAt, Instant deactivatedAt, long version) {}

    public record CampaignOption(String value, String labelEn, String labelAr) {}

    public record CampaignOptionsResponse(
            List<CampaignOption> salesChannels,
            List<CampaignOption> menuItems,
            List<CampaignOption> audienceSegments) {}

    public record SimulationRequest(
            @NotNull UUID brandId, @NotNull UUID salesChannelId,
            UUID customerId, @NotNull @Digits(integer = 15, fraction = 4) @PositiveOrZero
            @Schema(type = "string", pattern = "^[0-9]+(?:\\.[0-9]{1,4})?$") BigDecimal subtotal,
            @Size(max = 80) String couponCode,
            @Pattern(regexp = "DELIVERY|PICKUP|DINE_IN") String orderType,
            @NotNull Instant evaluatedAt) {}

    public record SimulationResponse(
            UUID campaignId, boolean eligible, List<String> reasons,
            String discountAmount, boolean wouldStack, String evaluatedStatus) {}

    public record PublicationRequest(
            @NotBlank @Size(max = 500) String confirmation,
            @NotNull Long version) {}

    public record DeactivationRequest(@NotBlank @Size(max = 500) String reason) {}

    public record CouponCreateRequest(
            @NotNull UUID promotionId,
            @NotBlank @Pattern(regexp = "[A-Z0-9_-]{3,80}") String code,
            @NotNull Instant startsAt, Instant endsAt,
            @NotNull @Positive Integer totalRedemptionLimit,
            @NotNull @Positive Integer perCustomerLimit) {}

    public record CouponBatchRequest(
            @NotNull UUID promotionId,
            @NotBlank @Pattern(regexp = "[A-Z0-9_-]{3,80}") String batchCode,
            @Pattern(regexp = "[A-Z0-9_-]{0,20}") String prefix,
            @NotNull @Min(1) @Max(10000) Integer quantity,
            @NotNull Instant startsAt, Instant endsAt,
            @NotNull @Positive Integer totalRedemptionLimit,
            @NotNull @Positive Integer perCustomerLimit) {}

    public record CouponBatchResponse(UUID batchId, String batchCode, List<CouponResponse> coupons) {}

    public record CouponResponse(
            UUID id, UUID promotionId, UUID batchId, String code,
            Instant startsAt, Instant endsAt, int totalRedemptionLimit,
            int perCustomerLimit, long redeemedCount, String status, long version) {}

    public record RedemptionResponse(
            UUID id, UUID couponId, String couponCode, UUID promotionId,
            UUID customerId, UUID orderId, String discountAmount,
            String status, Instant redeemedAt) {}
}
