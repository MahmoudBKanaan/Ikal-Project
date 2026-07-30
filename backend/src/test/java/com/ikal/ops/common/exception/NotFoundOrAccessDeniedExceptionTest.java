package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ErrorCodes;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link NotFoundOrAccessDeniedException} (SKB §15.4).
 *
 * <p><strong>Add {@code NotFoundOrAccessDeniedException}.</strong>
 */
@Tag("unit")
class NotFoundOrAccessDeniedExceptionTest {

    @Test
    void genericUsesStandardNotFoundOrAccessDeniedMessageKey() {
        NotFoundOrAccessDeniedException exception = NotFoundOrAccessDeniedException.generic();

        assertThat(exception.resolvedMessageKey())
                .isEqualTo(ErrorCodes.messageKey(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED));
        assertThat(exception.resourceType()).isEmpty();
        assertThat(exception.messageKey()).isEmpty();
        assertThat(exception).isInstanceOf(RuntimeException.class);
        assertThat(exception.getMessage()).isEqualTo("not_found_or_access_denied");
    }

    @Test
    void forResourceBuildsResourceScopedMessageKey() {
        NotFoundOrAccessDeniedException exception = NotFoundOrAccessDeniedException.forResource("order");

        assertThat(exception.resourceType()).contains("order");
        assertThat(exception.resolvedMessageKey()).isEqualTo("order.not_found_or_access_denied");
        assertThat(exception.getMessage()).isEqualTo("order.not_found_or_access_denied");
    }

    @Test
    void forResourceNormalizesHyphenAndCase() {
        NotFoundOrAccessDeniedException exception = NotFoundOrAccessDeniedException.forResource("Legal-Entity");

        assertThat(exception.resourceType()).contains("legal_entity");
        assertThat(exception.resolvedMessageKey()).isEqualTo("legal_entity.not_found_or_access_denied");
    }

    @Test
    void forMessageKeyUsesExplicitKey() {
        NotFoundOrAccessDeniedException exception =
                NotFoundOrAccessDeniedException.forMessageKey("order.not_found_or_access_denied");

        assertThat(exception.messageKey()).contains("order.not_found_or_access_denied");
        assertThat(exception.resourceType()).isEmpty();
        assertThat(exception.resolvedMessageKey()).isEqualTo("order.not_found_or_access_denied");
    }

    @Test
    void forResourceRejectsNullBlankAndUnsafeTokens() {
        assertThatThrownBy(() -> NotFoundOrAccessDeniedException.forResource(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> NotFoundOrAccessDeniedException.forResource(" "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> NotFoundOrAccessDeniedException.forResource("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> NotFoundOrAccessDeniedException.forResource("order.item"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void forMessageKeyRejectsNullBlankAndUnsafeKeys() {
        assertThatThrownBy(() -> NotFoundOrAccessDeniedException.forMessageKey(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> NotFoundOrAccessDeniedException.forMessageKey(" "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> NotFoundOrAccessDeniedException.forMessageKey("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> NotFoundOrAccessDeniedException.forMessageKey("Order.NotFound"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void messageDoesNotExposeSecretsOrEnumerationHints() {
        assertThat(NotFoundOrAccessDeniedException.forResource("brand").getMessage())
                .isEqualTo("brand.not_found_or_access_denied")
                .doesNotContain("password")
                .doesNotContain("token")
                .doesNotContain("exists");
    }

    @Test
    void knownResourceFactoriesResolveStableKeys() {
        assertThat(NotFoundOrAccessDeniedException.forResource("user").resolvedMessageKey())
                .isEqualTo("user.not_found_or_access_denied");
        assertThat(NotFoundOrAccessDeniedException.forResource("menu_item").resolvedMessageKey())
                .isEqualTo("menu_item.not_found_or_access_denied");
        assertThat(NotFoundOrAccessDeniedException.forResource("file").resolvedMessageKey())
                .isEqualTo("file.not_found_or_access_denied");
    }
}
