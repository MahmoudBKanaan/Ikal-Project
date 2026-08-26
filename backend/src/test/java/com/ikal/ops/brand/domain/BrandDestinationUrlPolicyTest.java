package com.ikal.ops.brand.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class BrandDestinationUrlPolicyTest {

    @Test
    void permitsHttpsAndTheAllowlistedAppDeepLinkScheme() {
        new BrandDestination(UUID.randomUUID(), BrandDestinationType.WEBSITE,
                "https://example.test/brand", "Website", "الموقع", 0);
        new BrandDestination(UUID.randomUUID(), BrandDestinationType.APP_DEEP_LINK,
                "ikal://brands/example", "App", "التطبيق", 0);
    }

    @Test
    void rejectsExecutableAndUnallowlistedSchemes() {
        assertThatThrownBy(() -> new BrandDestination(
                UUID.randomUUID(), BrandDestinationType.WEBSITE,
                "javascript:alert(1)", "Bad", "غير آمن", 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BrandDestination(
                UUID.randomUUID(), BrandDestinationType.WEBSITE,
                "ikal://brands/example", "Bad", "غير آمن", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
