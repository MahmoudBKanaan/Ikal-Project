package com.ikal.ops.common.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.exception.RequestBodyTooLargeException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.util.unit.DataSize;

@Tag("unit")
class RequestBodySizeLimitFilterTest {

    @Test
    void marksTheProductionConstructorForSpringInjection() throws Exception {
        var constructor = RequestBodySizeLimitFilter.class.getConstructor(
                DataSize.class, org.springframework.web.servlet.HandlerExceptionResolver.class);

        assertThat(constructor.isAnnotationPresent(Autowired.class)).isTrue();
    }

    @Test
    void rejectsDeclaredOversizedBodyBeforeApplicationReadsIt() {
        RequestBodySizeLimitFilter filter = new RequestBodySizeLimitFilter(DataSize.ofBytes(8));
        MockHttpServletRequest source = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        HttpServletRequest request = new HttpServletRequestWrapper(source) {
            @Override public long getContentLengthLong() { return 9; }
            @Override public int getContentLength() { return 9; }
        };
        AtomicBoolean invoked = new AtomicBoolean();

        assertThatThrownBy(() -> filter.doFilter(request, new MockHttpServletResponse(),
                        (req, res) -> invoked.set(true)))
                .isInstanceOf(RequestBodyTooLargeException.class);
        assertThat(invoked).isFalse();
    }

    @Test
    void rejectsChunkedBodyWhileItIsStreamed() {
        RequestBodySizeLimitFilter filter = new RequestBodySizeLimitFilter(DataSize.ofBytes(8));
        MockHttpServletRequest source = new MockHttpServletRequest("POST", "/api/v1/forms/contact");
        source.setContent("ninebytes".getBytes(StandardCharsets.UTF_8));
        HttpServletRequest chunked = new HttpServletRequestWrapper(source) {
            @Override public long getContentLengthLong() { return -1; }
            @Override public int getContentLength() { return -1; }
        };

        assertThatThrownBy(() -> filter.doFilter(chunked, new MockHttpServletResponse(),
                        (req, res) -> req.getInputStream().readAllBytes()))
                .isInstanceOf(RequestBodyTooLargeException.class);
    }

    @Test
    void allowsBodyAtExactConfiguredLimit() throws Exception {
        RequestBodySizeLimitFilter filter = new RequestBodySizeLimitFilter(DataSize.ofBytes(8));
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setContent("12345678".getBytes(StandardCharsets.UTF_8));
        AtomicBoolean invoked = new AtomicBoolean();

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            req.getInputStream().readAllBytes();
            invoked.set(true);
        });

        assertThat(invoked).isTrue();
    }

    @Test
    void refusesNonPositiveConfiguration() {
        assertThatThrownBy(() -> new RequestBodySizeLimitFilter(DataSize.ofBytes(0)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
