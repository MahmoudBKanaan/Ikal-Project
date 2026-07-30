package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

/**
 * Unit tests for {@link PageResponse}.
 *
 * <p><strong>Add pagination request and response utilities.</strong>
 */
@Tag("unit")
class PageResponseTest {

    @Test
    void of_computesNavigationForFirstOfMultiplePages() {
        PageResponse<String> page =
                PageResponse.of(List.of("a", "b"), 0, 2, 5L);

        assertThat(page.content()).containsExactly("a", "b");
        assertThat(page.page()).isZero();
        assertThat(page.size()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(5L);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isFalse();
        assertThat(page.empty()).isFalse();
        assertThat(page.hasNext()).isTrue();
        assertThat(page.hasPrevious()).isFalse();
        assertThat(page.numberOfElements()).isEqualTo(2);
    }

    @Test
    void of_computesNavigationForLastPage() {
        PageResponse<String> page =
                PageResponse.of(List.of("e"), 2, 2, 5L);

        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.first()).isFalse();
        assertThat(page.last()).isTrue();
        assertThat(page.hasNext()).isFalse();
        assertThat(page.hasPrevious()).isTrue();
    }

    @Test
    void of_withPaginationRequest_usesRequestPageAndSize() {
        PaginationRequest request = PaginationRequest.of(1, 10);
        PageResponse<Integer> page = PageResponse.of(List.of(1, 2), request, 25L);

        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(10);
        assertThat(page.totalElements()).isEqualTo(25L);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.hasPrevious()).isTrue();
        assertThat(page.hasNext()).isTrue();
    }

    @Test
    void emptyPage_hasZeroTotalsAndIsLast() {
        PageResponse<String> page = PageResponse.emptyPage(PaginationRequest.of(0, 20));

        assertThat(page.content()).isEmpty();
        assertThat(page.totalElements()).isZero();
        assertThat(page.totalPages()).isZero();
        assertThat(page.empty()).isTrue();
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isTrue();
        assertThat(page.hasNext()).isFalse();
        assertThat(page.hasPrevious()).isFalse();
    }

    @Test
    void emptyPage_defaults_usesDefaultPagination() {
        PageResponse<Object> page = PageResponse.emptyPage();
        assertThat(page.page()).isEqualTo(PaginationRequest.DEFAULT_PAGE);
        assertThat(page.size()).isEqualTo(PaginationRequest.DEFAULT_PAGE_SIZE);
    }

    @Test
    void totalPages_handlesBoundaries() {
        assertThat(PageResponse.totalPages(20, 0)).isZero();
        assertThat(PageResponse.totalPages(20, 1)).isEqualTo(1);
        assertThat(PageResponse.totalPages(20, 20)).isEqualTo(1);
        assertThat(PageResponse.totalPages(20, 21)).isEqualTo(2);
        assertThat(PageResponse.totalPages(10, 100)).isEqualTo(10);
    }

    @Test
    void of_rejectsInvalidArguments() {
        assertThatThrownBy(() -> PageResponse.of(List.of(), -1, 20, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("page");
        assertThatThrownBy(() -> PageResponse.of(List.of(), 0, 0, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("size");
        assertThatThrownBy(() -> PageResponse.of(List.of(), 0, 20, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("totalElements");
    }

    @Test
    void of_nullContent_becomesEmptyList() {
        PageResponse<String> page = PageResponse.of(null, 0, 10, 0L);
        assertThat(page.content()).isEmpty();
        assertThat(page.empty()).isTrue();
    }

    @Test
    void content_isImmutableCopy() {
        List<String> mutable = new java.util.ArrayList<>(List.of("x"));
        PageResponse<String> page = PageResponse.of(mutable, 0, 10, 1L);
        mutable.add("y");
        assertThat(page.content()).containsExactly("x");
        assertThatThrownBy(() -> page.content().add("z"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void map_transformsContentPreservingMeta() {
        PageResponse<Integer> source = PageResponse.of(List.of(1, 2), 0, 10, 2L);
        PageResponse<String> mapped = source.map(String::valueOf);

        assertThat(mapped.content()).containsExactly("1", "2");
        assertThat(mapped.page()).isEqualTo(source.page());
        assertThat(mapped.totalElements()).isEqualTo(source.totalElements());
        assertThat(mapped.totalPages()).isEqualTo(source.totalPages());
    }

    @Test
    void from_springPage_mapsContentAndMeta() {
        Page<String> springPage =
                new PageImpl<>(List.of("a", "b"), PageRequest.of(1, 2), 5L);
        PageResponse<String> page = PageResponse.from(springPage);

        assertThat(page.content()).containsExactly("a", "b");
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(5L);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.hasPrevious()).isTrue();
        assertThat(page.hasNext()).isTrue();
    }

    @Test
    void from_springPage_withMapper_mapsDtos() {
        Page<Integer> springPage =
                new PageImpl<>(List.of(10, 20), PageRequest.of(0, 2), 2L);
        PageResponse<String> page = PageResponse.from(springPage, n -> "id-" + n);

        assertThat(page.content()).containsExactly("id-10", "id-20");
        assertThat(page.totalElements()).isEqualTo(2L);
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isTrue();
    }

    @Test
    void pageResponse_fitsInsideApiResponseEnvelope() {
        PageResponse<String> data = PageResponse.of(List.of("item"), PaginationRequest.defaults(), 1L);
        ApiResponse<PageResponse<String>> envelope =
                ApiResponse.success(data, java.util.UUID.randomUUID(), "en");

        assertThat(envelope.success()).isTrue();
        assertThat(envelope.data().content()).containsExactly("item");
        assertThat(envelope.meta().requestId()).isNotNull();
        assertThat(envelope.meta().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
    }
}
