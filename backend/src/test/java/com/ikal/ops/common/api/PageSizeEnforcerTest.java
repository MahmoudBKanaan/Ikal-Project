package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PageSizeEnforcer}.
 *
 * <p><strong>Add maximum page-size enforcement.</strong>
 */
@Tag("unit")
class PageSizeEnforcerTest {

    @Test
    void defaults_usesDefaultMaxPageSize() {
        assertThat(PageSizeEnforcer.defaults().maxPageSize())
                .isEqualTo(PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE);
        assertThat(PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE).isEqualTo(100);
        assertThat(PaginationRequest.MAX_PAGE_SIZE).isEqualTo(PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE);
    }

    @Test
    void enforce_acceptsBoundaryValues() {
        PageSizeEnforcer enforcer = PageSizeEnforcer.defaults();
        assertThat(enforcer.enforce(1)).isEqualTo(1);
        assertThat(enforcer.enforce(PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE))
                .isEqualTo(PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE);
        assertThat(enforcer.enforce(20)).isEqualTo(20);
    }

    @Test
    void enforce_rejectsOversize_withoutClamping() {
        // Reject policy: never return a clamped value.
        assertThatThrownBy(() -> PageSizeEnforcer.enforceDefault(101))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maximum page size of 100");
        assertThatThrownBy(() -> PageSizeEnforcer.enforceDefault(10_000))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void enforce_rejectsNonPositive() {
        assertThatThrownBy(() -> PageSizeEnforcer.enforceDefault(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("greater than zero");
        assertThatThrownBy(() -> PageSizeEnforcer.enforceDefault(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void enforce_withCustomMax() {
        assertThat(PageSizeEnforcer.enforce(25, 50)).isEqualTo(25);
        assertThatThrownBy(() -> PageSizeEnforcer.enforce(51, 50))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maximum page size of 50");
    }

    @Test
    void enforceLimit_usesLimitWording() {
        assertThatThrownBy(() -> PageSizeEnforcer.enforceDefaultLimit(200))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("limit must not exceed maximum page size");
    }

    @Test
    void isWithinLimit() {
        PageSizeEnforcer enforcer = PageSizeEnforcer.defaults();
        assertThat(enforcer.isWithinLimit(1)).isTrue();
        assertThat(enforcer.isWithinLimit(100)).isTrue();
        assertThat(enforcer.isWithinLimit(0)).isFalse();
        assertThat(enforcer.isWithinLimit(101)).isFalse();
    }

    @Test
    void resolveAndEnforce_appliesDefaultThenEnforces() {
        PageSizeEnforcer enforcer = PageSizeEnforcer.defaults();
        assertThat(enforcer.resolveAndEnforce(null, 20)).isEqualTo(20);
        assertThat(enforcer.resolveAndEnforce(15, 20)).isEqualTo(15);
        assertThatThrownBy(() -> enforcer.resolveAndEnforce(101, 20))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> enforcer.resolveAndEnforce(null, 101))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_rejectsInvalidMax() {
        assertThatThrownBy(() -> new PageSizeEnforcer(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maxPageSize");
    }

    @Test
    void properties_enforcer_matchesConfiguredMax() {
        PaginationProperties properties = new PaginationProperties();
        properties.setMaxPageSize(50);
        properties.setDefaultPageSize(10);
        PageSizeEnforcer enforcer = properties.enforcer();
        assertThat(enforcer.maxPageSize()).isEqualTo(50);
        assertThat(enforcer.enforce(50)).isEqualTo(50);
        assertThatThrownBy(() -> enforcer.enforce(51)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void properties_enforcer_rejectsDefaultAboveMax() {
        PaginationProperties properties = new PaginationProperties();
        properties.setMaxPageSize(10);
        properties.setDefaultPageSize(20);
        assertThatThrownBy(properties::enforcer).isInstanceOf(IllegalStateException.class);
    }
}
