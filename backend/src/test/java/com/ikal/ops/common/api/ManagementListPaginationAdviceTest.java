package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;

class ManagementListPaginationAdviceTest {
    private final ManagementListPaginationAdvice advice = new ManagementListPaginationAdvice();

    @Test
    void paginatesLegacyManagementListWithStandardMetadata() throws Exception {
        ApiResponse<List<String>> body = ApiResponse.success(List.of("a", "b", "c", "d", "e"));

        ApiResponse<?> result = (ApiResponse<?>) advice.beforeBodyWrite(
                body, returnType(), MediaType.APPLICATION_JSON,
                MappingJackson2HttpMessageConverter.class,
                request("/api/v1/brands?page=1&size=2"), response());

        assertThat(result.data()).isInstanceOfSatisfying(PageResponse.class, page -> {
            assertThat(page.content()).containsExactly("c", "d");
            assertThat(page.page()).isEqualTo(1);
            assertThat(page.size()).isEqualTo(2);
            assertThat(page.totalElements()).isEqualTo(5);
            assertThat(page.hasNext()).isTrue();
            assertThat(page.hasPrevious()).isTrue();
        });
    }

    @Test
    void leavesPublicAndCustomerListsUnchanged() throws Exception {
        ApiResponse<List<String>> body = ApiResponse.success(List.of("a"));

        assertThat(advice.beforeBodyWrite(body, returnType(), MediaType.APPLICATION_JSON,
                MappingJackson2HttpMessageConverter.class,
                request("/api/v1/public/brands"), response())).isSameAs(body);
        assertThat(advice.beforeBodyWrite(body, returnType(), MediaType.APPLICATION_JSON,
                MappingJackson2HttpMessageConverter.class,
                request("/api/v1/customer/orders"), response())).isSameAs(body);
    }

    @Test
    void leavesExplicitlyBoundedManagementListsUnchanged() throws Exception {
        MethodParameter returnType = new MethodParameter(
                ManagementListPaginationAdviceTest.class
                        .getDeclaredMethod("boundedPreviewReturnType"),
                -1);

        assertThat(advice.supports(returnType, MappingJackson2HttpMessageConverter.class))
                .isFalse();
    }

    @Test
    void rejectsOversizedOrMalformedManagementPagination() throws Exception {
        ApiResponse<List<String>> body = ApiResponse.success(List.of("a"));

        assertThatThrownBy(() -> advice.beforeBodyWrite(body, returnType(),
                MediaType.APPLICATION_JSON, MappingJackson2HttpMessageConverter.class,
                request("/api/v1/brands?size=101"), response()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> advice.beforeBodyWrite(body, returnType(),
                MediaType.APPLICATION_JSON, MappingJackson2HttpMessageConverter.class,
                request("/api/v1/brands?page=attack"), response()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("page must be an integer");
    }

    @Test
    void safelySortsAllowlistedManagementFieldBeforePagination() throws Exception {
        ApiResponse<List<SortableItem>> body = ApiResponse.success(List.of(
                new SortableItem("B", "ACTIVE"), new SortableItem("A", "INACTIVE")));

        ApiResponse<?> result = (ApiResponse<?>) advice.beforeBodyWrite(
                body, returnType(), MediaType.APPLICATION_JSON,
                MappingJackson2HttpMessageConverter.class,
                request("/api/v1/brands?sort=nameEn&direction=asc&page=0&size=20"), response());

        assertThat(result.data()).isInstanceOfSatisfying(PageResponse.class, page ->
                assertThat(page.content()).extracting("nameEn").containsExactly("A", "B"));
    }

    @Test
    void rejectsUnknownSensitiveOrInjectedSortFields() throws Exception {
        ApiResponse<List<SortableItem>> body = ApiResponse.success(List.of(
                new SortableItem("A", "ACTIVE"), new SortableItem("B", "ACTIVE")));

        for (String attack : List.of("passwordHash", "nameEn;drop table users", "secret")) {
            assertThatThrownBy(() -> advice.beforeBodyWrite(body, returnType(),
                    MediaType.APPLICATION_JSON, MappingJackson2HttpMessageConverter.class,
                    request("/api/v1/brands?sort=" + attack.replace(" ", "%20")), response()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("sort field is not allowed");
        }
    }

    @Test
    void safelyFiltersAllowlistedFieldBeforeSortingAndPagination() throws Exception {
        ApiResponse<List<SortableItem>> body = ApiResponse.success(List.of(
                new SortableItem("Zeta", "ACTIVE"),
                new SortableItem("Alpha", "INACTIVE"),
                new SortableItem("Beta", "ACTIVE")));

        ApiResponse<?> result = (ApiResponse<?>) advice.beforeBodyWrite(
                body, returnType(), MediaType.APPLICATION_JSON,
                MappingJackson2HttpMessageConverter.class,
                request("/api/v1/brands?filterField=status&filterValue=active"
                        + "&sort=nameEn&direction=asc&page=0&size=1"), response());

        assertThat(result.data()).isInstanceOfSatisfying(PageResponse.class, page -> {
            assertThat(page.content()).extracting("nameEn").containsExactly("Beta");
            assertThat(page.totalElements()).isEqualTo(2);
            assertThat(page.hasNext()).isTrue();
        });
    }

    @Test
    void rejectsSensitiveIncompleteAndOversizedFilters() throws Exception {
        ApiResponse<List<SortableItem>> body = ApiResponse.success(List.of(
                new SortableItem("A", "ACTIVE")));

        assertThatThrownBy(() -> write(body,
                "/api/v1/brands?filterField=passwordHash&filterValue=secret"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("filter field is not allowed");
        assertThatThrownBy(() -> write(body, "/api/v1/brands?filterField=status"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("provided together");
        assertThatThrownBy(() -> write(body,
                "/api/v1/brands?filterField=nameEn&filterValue=" + "a".repeat(201)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("filterValue is too long");
    }

    private static MethodParameter returnType() throws Exception {
        return new MethodParameter(ManagementListPaginationAdviceTest.class
                .getDeclaredMethod("sampleReturnType"), -1);
    }

    private static ApiResponse<List<String>> sampleReturnType() {
        return null;
    }

    @UnpagedManagementList
    private static ApiResponse<List<String>> boundedPreviewReturnType() {
        return null;
    }

    private static ServerHttpRequest request(String uri) {
        return new org.springframework.http.server.ServletServerHttpRequest(
                new org.springframework.mock.web.MockHttpServletRequest("GET", URI.create(uri).getPath()) {{
                    setQueryString(URI.create(uri).getQuery());
                }});
    }

    private static ServerHttpResponse response() {
        return new org.springframework.http.server.ServletServerHttpResponse(
                new org.springframework.mock.web.MockHttpServletResponse());
    }

    private Object write(Object body, String uri) throws Exception {
        return advice.beforeBodyWrite(body, returnType(), MediaType.APPLICATION_JSON,
                MappingJackson2HttpMessageConverter.class, request(uri), response());
    }

    private record SortableItem(String nameEn, String status) { }
}
