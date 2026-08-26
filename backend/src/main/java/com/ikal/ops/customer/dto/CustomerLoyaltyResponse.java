package com.ikal.ops.customer.dto;

import java.time.Instant;
import java.util.UUID;

/** Authoritative MOB-19 loyalty summary for the authenticated customer. */
public record CustomerLoyaltyResponse(
        UUID accountId,
        long pointsBalance,
        long availablePoints,
        long lifetimePointsEarned,
        long lifetimePointsRedeemed,
        String tierCode,
        String tierName,
        String tierNameEn,
        String tierNameAr,
        Long nextTierPoints,
        long pointsExpiring,
        Instant pointsExpiryAt) {
}
