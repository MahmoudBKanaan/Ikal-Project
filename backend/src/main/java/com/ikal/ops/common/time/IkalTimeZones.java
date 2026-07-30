package com.ikal.ops.common.time;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Timezone constants and helpers for Ikal operations (SKB §18.1).
 *
 * <p><strong>Add timezone constants for Asia/Riyadh.</strong>
 *
 * <p>Business / company default timezone is {@link #ASIA_RIYADH_ID} ({@code Asia/Riyadh}). Technical
 * timestamps remain UTC ({@link Instant} / DB {@code timestamptz}); use Riyadh only for business
 * dates, report windows, and company {@code timezone} defaults.
 *
 * @see #ZONE_ASIA_RIYADH
 * @see #ZONE_UTC
 */
public final class IkalTimeZones {

    /**
     * IANA timezone id for Saudi Arabia (Riyadh) — SKB §18.1 company default.
     */
    public static final String ASIA_RIYADH_ID = "Asia/Riyadh";

    /**
     * Alias of {@link #ASIA_RIYADH_ID} for “default business timezone” call sites.
     */
    public static final String DEFAULT_BUSINESS_ZONE_ID = ASIA_RIYADH_ID;

    /**
     * IANA id for UTC (storage / technical timestamps).
     */
    public static final String UTC_ID = "UTC";

    /**
     * {@link ZoneId} for Asia/Riyadh (normalized, non-null).
     */
    public static final ZoneId ZONE_ASIA_RIYADH = ZoneId.of(ASIA_RIYADH_ID);

    /**
     * Default business {@link ZoneId} (alias of {@link #ZONE_ASIA_RIYADH}).
     */
    public static final ZoneId DEFAULT_BUSINESS_ZONE = ZONE_ASIA_RIYADH;

    /**
     * UTC zone for technical timestamps (same rules as DB/JDBC {@code time_zone: UTC}).
     */
    public static final ZoneId ZONE_UTC = ZoneOffset.UTC;

    /**
     * First-class zone ids used by Ikal defaults (business Riyadh + technical UTC).
     */
    public static final Set<String> KNOWN_DEFAULT_ZONE_IDS = Set.of(ASIA_RIYADH_ID, UTC_ID);

    private IkalTimeZones() {
    }

    /**
     * Default business timezone id ({@link #ASIA_RIYADH_ID}).
     */
    public static String defaultBusinessZoneId() {
        return DEFAULT_BUSINESS_ZONE_ID;
    }

    /**
     * Default business {@link ZoneId} ({@link #ZONE_ASIA_RIYADH}).
     */
    public static ZoneId defaultBusinessZone() {
        return DEFAULT_BUSINESS_ZONE;
    }

    /**
     * Returns {@code true} when {@code zoneId} is Asia/Riyadh (case-sensitive IANA match after
     * trim; also accepts equal {@link ZoneId}).
     */
    public static boolean isAsiaRiyadh(String zoneId) {
        if (zoneId == null || zoneId.isBlank()) {
            return false;
        }
        return ASIA_RIYADH_ID.equals(zoneId.trim());
    }

    /**
     * Returns {@code true} when the zone is the default business zone (Asia/Riyadh).
     */
    public static boolean isDefaultBusinessZone(ZoneId zoneId) {
        return zoneId != null && ZONE_ASIA_RIYADH.equals(zoneId);
    }

    /**
     * Returns {@code true} when the zone id string is the default business zone.
     */
    public static boolean isDefaultBusinessZone(String zoneId) {
        return isAsiaRiyadh(zoneId);
    }

    /**
     * Parses an IANA zone id. Blank/null → {@link #ZONE_ASIA_RIYADH} (company default).
     *
     * @throws IllegalArgumentException if non-blank and not a valid IANA zone
     */
    public static ZoneId resolve(String zoneId) {
        if (zoneId == null || zoneId.isBlank()) {
            return ZONE_ASIA_RIYADH;
        }
        return requireValid(zoneId);
    }

    /**
     * Resolves to the IANA string form (blank → {@link #ASIA_RIYADH_ID}).
     */
    public static String resolveId(String zoneId) {
        return resolve(zoneId).getId();
    }

    /**
     * Requires a non-blank valid IANA timezone id (no defaulting).
     *
     * @throws IllegalArgumentException if blank or unknown
     */
    public static ZoneId requireValid(String zoneId) {
        if (zoneId == null || zoneId.isBlank()) {
            throw new IllegalArgumentException("timezone is required");
        }
        String trimmed = zoneId.trim();
        if (UTC_ID.equalsIgnoreCase(trimmed)) {
            return ZONE_UTC;
        }
        try {
            return ZoneId.of(trimmed);
        } catch (Exception ex) {
            throw new IllegalArgumentException("timezone must be a valid IANA zone id", ex);
        }
    }

    /**
     * Requires a valid IANA id and returns its canonical {@link ZoneId#getId()} string.
     */
    public static String requireValidId(String zoneId) {
        return requireValid(zoneId).getId();
    }

    /**
     * Returns {@code true} when {@code zoneId} is a known IANA zone (blank is not valid).
     */
    public static boolean isValid(String zoneId) {
        if (zoneId == null || zoneId.isBlank()) {
            return false;
        }
        try {
            ZoneId.of(zoneId.trim());
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * Clock fixed to the Asia/Riyadh zone (system instant, Riyadh zone rules).
     */
    public static Clock riyadhClock() {
        return Clock.system(ZONE_ASIA_RIYADH);
    }

    /**
     * Clock fixed to UTC (technical timestamps).
     */
    public static Clock utcClock() {
        return Clock.systemUTC();
    }

    /**
     * Current business local date in Asia/Riyadh.
     */
    public static LocalDate todayInRiyadh() {
        return LocalDate.now(ZONE_ASIA_RIYADH);
    }

    /**
     * Current business local date-time in Asia/Riyadh.
     */
    public static LocalDateTime nowInRiyadh() {
        return LocalDateTime.now(ZONE_ASIA_RIYADH);
    }

    /**
     * Current zoned date-time in Asia/Riyadh.
     */
    public static ZonedDateTime nowZonedInRiyadh() {
        return ZonedDateTime.now(ZONE_ASIA_RIYADH);
    }

    /**
     * Converts an instant to a zoned date-time in Asia/Riyadh for presentation/reporting.
     */
    public static ZonedDateTime toRiyadh(Instant instant) {
        Objects.requireNonNull(instant, "instant is required");
        return instant.atZone(ZONE_ASIA_RIYADH);
    }

    /**
     * Converts an instant to a zoned date-time in UTC.
     */
    public static ZonedDateTime toUtc(Instant instant) {
        Objects.requireNonNull(instant, "instant is required");
        return instant.atZone(ZONE_UTC);
    }

    /**
     * Normalizes a stored company timezone string: trim; blank → Asia/Riyadh; must be valid IANA.
     * Does not lower-case (IANA ids are case-sensitive; {@code Asia/Riyadh} is canonical).
     */
    public static String normalizeCompanyTimezone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return ASIA_RIYADH_ID;
        }
        String trimmed = timezone.trim();
        // Common accidental casing for the default zone.
        if ("asia/riyadh".equals(trimmed.toLowerCase(Locale.ROOT))) {
            return ASIA_RIYADH_ID;
        }
        if (UTC_ID.equalsIgnoreCase(trimmed)) {
            return UTC_ID;
        }
        return requireValidId(trimmed);
    }
}
