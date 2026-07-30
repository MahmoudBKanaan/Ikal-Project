package com.ikal.ops.common.config;

import com.ikal.ops.common.exception.RequestBodyTooLargeException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** Enforces the SKB request-body limit for declared-length and chunked API requests. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public final class RequestBodySizeLimitFilter extends OncePerRequestFilter {
    private final long maximumBytes;
    private final HandlerExceptionResolver exceptionResolver;

    @Autowired
    public RequestBodySizeLimitFilter(
            @Value("${ikal.http.max-request-body-size:10MB}") DataSize maximumSize,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.maximumBytes = maximumSize.toBytes();
        this.exceptionResolver = exceptionResolver;
        if (maximumBytes < 1) throw new IllegalArgumentException("request body limit must be positive");
    }

    RequestBodySizeLimitFilter(DataSize maximumSize) {
        this(maximumSize, null);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getContentLengthLong() > maximumBytes) {
            RequestBodyTooLargeException exception = new RequestBodyTooLargeException();
            if (exceptionResolver == null) throw exception;
            exceptionResolver.resolveException(request, response, null, exception);
            return;
        }
        chain.doFilter(new LimitedRequest(request, maximumBytes), response);
    }

    private static final class LimitedRequest extends HttpServletRequestWrapper {
        private final long maximumBytes;
        private LimitedRequest(HttpServletRequest request, long maximumBytes) {
            super(request);
            this.maximumBytes = maximumBytes;
        }
        @Override public ServletInputStream getInputStream() throws IOException {
            return new LimitedInputStream(super.getInputStream(), maximumBytes);
        }
    }

    private static final class LimitedInputStream extends ServletInputStream {
        private final ServletInputStream delegate;
        private final long maximumBytes;
        private long consumed;
        private LimitedInputStream(ServletInputStream delegate, long maximumBytes) {
            this.delegate = delegate;
            this.maximumBytes = maximumBytes;
        }
        @Override public int read() throws IOException {
            int value = delegate.read();
            if (value >= 0) verify(++consumed);
            return value;
        }
        @Override public int read(byte[] bytes, int offset, int length) throws IOException {
            int count = delegate.read(bytes, offset, length);
            if (count > 0) verify(consumed += count);
            return count;
        }
        private void verify(long size) {
            if (size > maximumBytes) throw new RequestBodyTooLargeException();
        }
        @Override public boolean isFinished() { return delegate.isFinished(); }
        @Override public boolean isReady() { return delegate.isReady(); }
        @Override public void setReadListener(ReadListener listener) { delegate.setReadListener(listener); }
    }
}
