package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add pagination request and response utilities.
 *
 * <p>SKB §9.5 — shared pagination request/response types for list endpoints.
 */
@Tag("unit")
class PaginationRequestAndResponseUtilitiesTest {

    private static final Path PAGINATION_REQUEST = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "api", "PaginationRequest.java");
    private static final Path PAGE_RESPONSE =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "PageResponse.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path COMMON_README = Path.of("docs", "modules", "common", "README.md");

    @Test
    void should_documentPaginationRequestAndResponseUtilities() throws IOException {
        String requestSource = Files.readString(PAGINATION_REQUEST, StandardCharsets.UTF_8);
        String responseSource = Files.readString(PAGE_RESPONSE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String readme = Files.readString(COMMON_README, StandardCharsets.UTF_8);

        assertThat(requestSource)
                .contains("Add pagination request and response utilities")
                .contains("DEFAULT_PAGE")
                .contains("DEFAULT_PAGE_SIZE")
                .contains("MAX_PAGE_SIZE")
                .contains("public static PaginationRequest of")
                .contains("toPageable")
                .contains("offset()");

        assertThat(responseSource)
                .contains("Add pagination request and response utilities")
                .contains("totalElements")
                .contains("totalPages")
                .contains("hasNext")
                .contains("hasPrevious")
                .contains("public static <T> PageResponse<T> of")
                .contains("from(Page");

        assertThat(standards)
                .contains("### Pagination request and response utilities (mandatory)")
                .contains("**Add pagination request and response utilities.**")
                .contains("PaginationRequest")
                .contains("PageResponse")
                .contains("MAX_PAGE_SIZE");

        assertThat(readme).contains("PaginationRequest").contains("PageResponse");
    }

    @Test
    void should_provideWorkingRequestAndResponseUtilities() {
        PaginationRequest request = PaginationRequest.of(null, null);
        assertThat(request.page()).isEqualTo(PaginationRequest.DEFAULT_PAGE);
        assertThat(request.size()).isEqualTo(PaginationRequest.DEFAULT_PAGE_SIZE);

        PageResponse<String> page = PageResponse.of(List.of("one"), request, 1L);
        assertThat(page.content()).containsExactly("one");
        assertThat(page.totalPages()).isEqualTo(1);
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isTrue();
    }

    @Test
    void should_exposeTypesInCommonApiPackage() {
        assertThat(PaginationRequest.class.getPackageName()).isEqualTo("com.ikal.ops.common.api");
        assertThat(PageResponse.class.getPackageName()).isEqualTo("com.ikal.ops.common.api");
    }
}
