package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

/**
 * Unit tests for {@link PaginationRequest}.
 *
 * <p><strong>Add pagination request and response utilities.</strong>
 */
@Tag("unit")
class PaginationRequestTest {

    @Test
    void of_appliesDefaultsWhenArgumentsNull() {
        PaginationRequest request = PaginationRequest.of(null, null);

        assertThat(request.page()).isEqualTo(PaginationRequest.DEFAULT_PAGE);
        assertThat(request.size()).isEqualTo(PaginationRequest.DEFAULT_PAGE_SIZE);
        assertThat(request.isFirstPage()).isTrue();
    }

    @Test
    void defaults_matchesDefaultConstants() {
        assertThat(PaginationRequest.defaults())
                .isEqualTo(new PaginationRequest(
                        PaginationRequest.DEFAULT_PAGE, PaginationRequest.DEFAULT_PAGE_SIZE));
    }

    @Test
    void of_preservesExplicitPageAndSize() {
        PaginationRequest request = PaginationRequest.of(2, 50);

        assertThat(request.page()).isEqualTo(2);
        assertThat(request.size()).isEqualTo(50);
        assertThat(request.offset()).isEqualTo(100);
        assertThat(request.offsetAsLong()).isEqualTo(100L);
        assertThat(request.isFirstPage()).isFalse();
    }

    @Test
    void constructor_rejectsNegativePage() {
        assertThatThrownBy(() -> new PaginationRequest(-1, 20))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("page");
        assertThatThrownBy(() -> PaginationRequest.of(-1, 20))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_rejectsNonPositiveSize() {
        assertThatThrownBy(() -> new PaginationRequest(0, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("size");
        assertThatThrownBy(() -> new PaginationRequest(0, -5))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_rejectsSizeAboveMax() {
        // Maximum page-size enforcement: reject, do not clamp.
        assertThatThrownBy(() -> new PaginationRequest(0, PaginationRequest.MAX_PAGE_SIZE + 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maximum page size");
        assertThatThrownBy(() -> PaginationRequest.of(0, PaginationRequest.MAX_PAGE_SIZE + 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PaginationRequest.validatePageSize(PaginationRequest.MAX_PAGE_SIZE + 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_allowsMaxPageSize() {
        PaginationRequest request = new PaginationRequest(0, PaginationRequest.MAX_PAGE_SIZE);
        assertThat(request.size()).isEqualTo(PaginationRequest.MAX_PAGE_SIZE);
    }

    @Test
    void toPageable_matchesPageAndSizeUnsorted() {
        PaginationRequest request = PaginationRequest.of(3, 15);
        Pageable pageable = request.toPageable();

        assertThat(pageable.getPageNumber()).isEqualTo(3);
        assertThat(pageable.getPageSize()).isEqualTo(15);
        assertThat(pageable.getSort().isSorted()).isFalse();
    }

    @Test
    void withPage_and_withSize_returnCopies() {
        PaginationRequest base = PaginationRequest.of(1, 10);

        assertThat(base.withPage(4)).isEqualTo(new PaginationRequest(4, 10));
        assertThat(base.withSize(25)).isEqualTo(new PaginationRequest(1, 25));
        assertThat(base).isEqualTo(new PaginationRequest(1, 10));
    }

    @Test
    void validate_acceptsValidAndRejectsInvalid() {
        PaginationRequest.validate(0, 20);
        assertThatThrownBy(() -> PaginationRequest.validate(-1, 20))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PaginationRequest.validate(0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PaginationRequest.validate(0, PaginationRequest.MAX_PAGE_SIZE + 1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
