package com.ikal.ops.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.ServletException;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class PublicReadCacheHeaderFilterTest {

    private final PublicReadCacheHeaderFilter filter = new PublicReadCacheHeaderFilter();

    @Test
    void cachesPublicGetBrieflyAndVariesByLocale() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/public/brands");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader(HttpHeaders.CACHE_CONTROL))
                .isEqualTo(PublicReadCacheHeaderFilter.PUBLIC_READ_CACHE_CONTROL);
        assertThat(response.getHeaders(HttpHeaders.VARY)).contains(HttpHeaders.ACCEPT_LANGUAGE);
    }

    @Test
    void leavesWritesAndNonPublicApisOnSecurityDefaults() throws ServletException, IOException {
        MockHttpServletResponse writeResponse = apply("POST", "/api/v1/public/contact-messages");
        MockHttpServletResponse privateResponse = apply("GET", "/api/v1/management/brands");

        assertThat(writeResponse.getHeader(HttpHeaders.CACHE_CONTROL)).isNull();
        assertThat(privateResponse.getHeader(HttpHeaders.CACHE_CONTROL)).isNull();
    }

    private MockHttpServletResponse apply(String method, String path)
            throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
