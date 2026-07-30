package com.ikal.ops.common.time;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link IkalTimeZones}.
 *
 * <p><strong>Add timezone constants for Asia/Riyadh.</strong>
 */
@Tag("unit")
class IkalTimeZonesTest {

    @Test
    void asiaRiyadhConstants_areCanonical() {
        assertThat(IkalTimeZones.ASIA_RIYADH_ID).isEqualTo("Asia/Riyadh");
        assertThat(IkalTimeZones.DEFAULT_BUSINESS_ZONE_ID).isEqualTo("Asia/Riyadh");
        assertThat(IkalTimeZones.ZONE_ASIA_RIYADH).isEqualTo(ZoneId.of("Asia/Riyadh"));
        assertThat(IkalTimeZones.DEFAULT_BUSINESS_ZONE).isSameAs(IkalTimeZones.ZONE_ASIA_RIYADH);
        assertThat(IkalTimeZones.defaultBusinessZoneId()).isEqualTo("Asia/Riyadh");
        assertThat(IkalTimeZones.defaultBusinessZone()).isEqualTo(ZoneId.of("Asia/Riyadh"));
        assertThat(IkalTimeZones.ZONE_UTC).isEqualTo(ZoneOffset.UTC);
        assertThat(IkalTimeZones.UTC_ID).isEqualTo("UTC");
        assertThat(IkalTimeZones.KNOWN_DEFAULT_ZONE_IDS).containsExactlyInAnyOrder("Asia/Riyadh", "UTC");
    }

    @Test
    void isAsiaRiyadh_and_isDefaultBusinessZone() {
        assertThat(IkalTimeZones.isAsiaRiyadh("Asia/Riyadh")).isTrue();
        assertThat(IkalTimeZones.isAsiaRiyadh(" Asia/Riyadh ")).isTrue();
        assertThat(IkalTimeZones.isAsiaRiyadh("UTC")).isFalse();
        assertThat(IkalTimeZones.isAsiaRiyadh(null)).isFalse();
        assertThat(IkalTimeZones.isDefaultBusinessZone(IkalTimeZones.ZONE_ASIA_RIYADH)).isTrue();
        assertThat(IkalTimeZones.isDefaultBusinessZone("Asia/Riyadh")).isTrue();
        assertThat(IkalTimeZones.isDefaultBusinessZone(ZoneOffset.UTC)).isFalse();
    }

    @Test
    void resolve_defaultsBlankToAsiaRiyadh() {
        assertThat(IkalTimeZones.resolve(null)).isEqualTo(IkalTimeZones.ZONE_ASIA_RIYADH);
        assertThat(IkalTimeZones.resolve("")).isEqualTo(IkalTimeZones.ZONE_ASIA_RIYADH);
        assertThat(IkalTimeZones.resolve("  ")).isEqualTo(IkalTimeZones.ZONE_ASIA_RIYADH);
        assertThat(IkalTimeZones.resolveId(null)).isEqualTo("Asia/Riyadh");
        assertThat(IkalTimeZones.resolve("UTC")).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    void requireValid_rejectsUnknownAndBlank() {
        assertThat(IkalTimeZones.requireValid("Asia/Riyadh").getId()).isEqualTo("Asia/Riyadh");
        assertThat(IkalTimeZones.requireValidId("Europe/London")).isEqualTo("Europe/London");
        assertThatThrownBy(() -> IkalTimeZones.requireValid(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("required");
        assertThatThrownBy(() -> IkalTimeZones.requireValid("Not/A_Real_Zone"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("IANA");
        assertThat(IkalTimeZones.isValid("Asia/Riyadh")).isTrue();
        assertThat(IkalTimeZones.isValid("bogus")).isFalse();
        assertThat(IkalTimeZones.isValid(null)).isFalse();
    }

    @Test
    void normalizeCompanyTimezone_defaultsAndFixesRiyadhCasing() {
        assertThat(IkalTimeZones.normalizeCompanyTimezone(null)).isEqualTo("Asia/Riyadh");
        assertThat(IkalTimeZones.normalizeCompanyTimezone("")).isEqualTo("Asia/Riyadh");
        assertThat(IkalTimeZones.normalizeCompanyTimezone("asia/riyadh")).isEqualTo("Asia/Riyadh");
        assertThat(IkalTimeZones.normalizeCompanyTimezone("UTC")).isEqualTo("UTC");
        assertThatThrownBy(() -> IkalTimeZones.normalizeCompanyTimezone("Invalid/Zone"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void riyadhHelpers_useAsiaRiyadhZone() {
        assertThat(IkalTimeZones.riyadhClock().getZone()).isEqualTo(IkalTimeZones.ZONE_ASIA_RIYADH);
        assertThat(IkalTimeZones.utcClock().getZone()).isEqualTo(ZoneOffset.UTC);
        assertThat(IkalTimeZones.todayInRiyadh()).isNotNull();
        assertThat(IkalTimeZones.nowInRiyadh()).isNotNull();
        assertThat(IkalTimeZones.nowZonedInRiyadh().getZone()).isEqualTo(IkalTimeZones.ZONE_ASIA_RIYADH);

        Instant instant = Instant.parse("2026-01-15T12:00:00Z");
        assertThat(IkalTimeZones.toRiyadh(instant).getZone()).isEqualTo(IkalTimeZones.ZONE_ASIA_RIYADH);
        assertThat(IkalTimeZones.toUtc(instant).getZone()).isEqualTo(ZoneOffset.UTC);
    }
}
