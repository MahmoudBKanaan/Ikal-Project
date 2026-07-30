package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PageStatusTest {

    @Test
    void definesExactControlledLifecycleValues() {
        assertThat(PageStatus.values()).extracting(Enum::name)
                .containsExactly("DRAFT", "PUBLISHED", "ARCHIVED");
    }

    @Test
    void allowsOnlyDefinedPageLifecycleTransitions() {
        assertThat(PageStatus.DRAFT.canTransitionTo(PageStatus.PUBLISHED)).isTrue();
        assertThat(PageStatus.DRAFT.canTransitionTo(PageStatus.ARCHIVED)).isTrue();
        assertThat(PageStatus.PUBLISHED.canTransitionTo(PageStatus.DRAFT)).isTrue();
        assertThat(PageStatus.PUBLISHED.canTransitionTo(PageStatus.ARCHIVED)).isTrue();
        assertThat(PageStatus.ARCHIVED.canTransitionTo(PageStatus.DRAFT)).isTrue();

        assertThat(PageStatus.ARCHIVED.canTransitionTo(PageStatus.PUBLISHED)).isFalse();
        for (PageStatus status : PageStatus.values()) {
            assertThat(status.canTransitionTo(status)).isFalse();
            assertThat(status.canTransitionTo(null)).isFalse();
        }
    }
}
