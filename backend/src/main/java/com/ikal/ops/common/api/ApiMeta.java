package com.ikal.ops.common.api;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Standard API response metadata (SKB §15.3).
 *
 * <p><strong>Ensure request ID is included in every response meta.</strong> {@code requestId} is
 * required on every {@code ApiMeta} instance used in API responses (SKB §9.5 / §15.3).
 *
 * <p>Includes {@code direction} for client RTL/LTR rendering (SKB §8.8):
 *
 * <ul>
 *   <li><strong>Set {@code direction = RTL} for Arabic</strong> (locale {@code ar} and variants).
 *   <li><strong>Set {@code direction = LTR} for English</strong> (locale {@code en} and variants;
 *       also the default for non-Arabic locales).
 * </ul>
 *
 * <p><strong>Add API tests for {@code ApiMeta.direction}.</strong> Wire-format and
 * Accept-Language mapping are covered by {@code ApiMetaDirectionApiTest}.
 */
public record ApiMeta(
        UUID requestId,
        Instant timestamp,
        String locale,
        String direction
) {

    public static final String DEFAULT_LOCALE = "en";

    /**
     * Left-to-right text direction.
     *
     * <p><strong>Set {@code direction = LTR} for English.</strong>
     */
    public static final String DIRECTION_LTR = "LTR";

    /**
     * Right-to-left text direction.
     *
     * <p><strong>Set {@code direction = RTL} for Arabic.</strong>
     */
    public static final String DIRECTION_RTL = "RTL";

    public static final String DEFAULT_DIRECTION = DIRECTION_LTR;

    public ApiMeta {
        // Ensure request ID is included in every response meta (SKB §15.3 / §9.5).
        requestId = Objects.requireNonNull(requestId, "requestId is required");
        timestamp = Objects.requireNonNull(timestamp, "timestamp is required");
        locale = normalizeLocale(locale);
        direction = normalizeDirection(direction, locale);
    }

    /**
     * Builds metadata for the current instant, deriving direction from locale when not supplied.
     */
    public static ApiMeta now(UUID requestId, String locale) {
        return of(requestId, Instant.now(), locale);
    }

    /**
     * Builds metadata with direction derived from locale (SKB §8.8).
     */
    public static ApiMeta of(UUID requestId, Instant timestamp, String locale) {
        return new ApiMeta(requestId, timestamp, locale, null);
    }

    /**
     * Builds metadata with an explicit direction (still normalized to {@code LTR} / {@code RTL}).
     */
    public static ApiMeta of(UUID requestId, Instant timestamp, String locale, String direction) {
        return new ApiMeta(requestId, timestamp, locale, direction);
    }

    /**
     * Resolves text direction from a locale code (SKB §8.8).
     *
     * <ul>
     *   <li><strong>Set {@code direction = RTL} for Arabic</strong> — primary language tag
     *       {@code ar} and regional variants ({@code ar-SA}, {@code ar-sa}, …).
     *   <li><strong>Set {@code direction = LTR} for English</strong> — primary language tag
     *       {@code en} and regional variants ({@code en-US}, {@code en-GB}, …). Non-Arabic
     *       locales (including English and the default) use LTR.
     * </ul>
     */
    public static String directionForLocale(String locale) {
        String normalized = normalizeLocale(locale);
        if (isArabicLocale(normalized)) {
            // Set direction = RTL for Arabic.
            return DIRECTION_RTL;
        }
        // Set direction = LTR for English (and other non-Arabic locales / default).
        return DIRECTION_LTR;
    }

    /**
     * Returns {@code true} when the normalized locale is Arabic ({@code ar} or {@code ar-…}).
     */
    public static boolean isArabicLocale(String locale) {
        String normalized = normalizeLocale(locale);
        return normalized.equals("ar") || normalized.startsWith("ar-");
    }

    /**
     * Returns {@code true} when the normalized locale is English ({@code en} or {@code en-…}).
     */
    public static boolean isEnglishLocale(String locale) {
        String normalized = normalizeLocale(locale);
        return normalized.equals("en") || normalized.startsWith("en-");
    }

    private static String normalizeLocale(String locale) {
        if (locale == null || locale.isBlank()) {
            return DEFAULT_LOCALE;
        }
        return locale.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static String normalizeDirection(String direction, String normalizedLocale) {
        if (direction == null || direction.isBlank()) {
            return directionForLocale(normalizedLocale);
        }
        String normalized = direction.trim().toUpperCase(Locale.ROOT);
        if (DIRECTION_RTL.equals(normalized) || DIRECTION_LTR.equals(normalized)) {
            return normalized;
        }
        throw new IllegalArgumentException("direction must be LTR or RTL");
    }
}
