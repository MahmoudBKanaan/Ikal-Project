package com.ikal.ops.common.context;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Unit tests for safe client IP resolution (SKB §15.5).
 *
 * <p><strong>Add safe client IP resolution.</strong>
 */
@Tag("unit")
class ClientIpResolverTest {

    @Test
    void defaultDoesNotTrustForwardedHeaders() {
        ClientIpResolver resolver = new ClientIpResolver(false);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.9");
        request.addHeader(ClientIpResolver.FORWARDED_FOR_HEADER, "203.0.113.10, 10.0.0.2");
        request.addHeader(ClientIpResolver.REAL_IP_HEADER, "198.51.100.1");

        assertThat(resolver.trustsForwardedHeaders()).isFalse();
        assertThat(resolver.resolve(request)).isEqualTo("10.0.0.9");
        assertThat(resolver.resolve(
                        "203.0.113.10, 10.0.0.2",
                        "198.51.100.1",
                        "for=203.0.113.99",
                        "10.0.0.9"))
                .isEqualTo("10.0.0.9");
    }

    @Test
    void whenTrustedUsesFirstValidXForwardedForIp() {
        ClientIpResolver resolver = new ClientIpResolver(true);

        assertThat(resolver.resolve("203.0.113.10, 10.0.0.2", null, null, "10.0.0.9"))
                .isEqualTo("203.0.113.10");
        assertThat(resolver.resolve("  203.0.113.10  ,10.0.0.2", null, null, "10.0.0.9"))
                .isEqualTo("203.0.113.10");
    }

    @Test
    void whenTrustedSkipsInvalidXForwardedForEntries() {
        ClientIpResolver resolver = new ClientIpResolver(true);

        assertThat(resolver.resolve("not-an-ip, 203.0.113.50, 10.0.0.1", null, null, "127.0.0.1"))
                .isEqualTo("203.0.113.50");
        assertThat(resolver.resolve("unknown, evil.example.com, 203.0.113.77", null, null, "127.0.0.1"))
                .isEqualTo("203.0.113.77");
    }

    @Test
    void whenTrustedFallsBackToXRealIpThenForwardedThenRemote() {
        ClientIpResolver resolver = new ClientIpResolver(true);

        assertThat(resolver.resolve(null, "198.51.100.20", null, "10.0.0.9"))
                .isEqualTo("198.51.100.20");
        assertThat(resolver.resolve("bad", "also-bad", "for=203.0.113.88;proto=https", "10.0.0.9"))
                .isEqualTo("203.0.113.88");
        assertThat(resolver.resolve("bad", "bad", "for=bad", "10.0.0.9")).isEqualTo("10.0.0.9");
    }

    @Test
    void whenTrustedParsesQuotedIpv6InForwardedHeader() {
        ClientIpResolver resolver = new ClientIpResolver(true);

        assertThat(resolver.resolve(null, null, "for=\"[2001:db8::1]\";proto=https", "127.0.0.1"))
                .isEqualTo("2001:db8::1");
    }

    @Test
    void rejectsHostnamesAndGarbage() {
        ClientIpResolver resolver = new ClientIpResolver(true);

        assertThat(resolver.sanitizeAndValidate("example.com")).isNull();
        assertThat(resolver.sanitizeAndValidate("unknown")).isNull();
        assertThat(resolver.sanitizeAndValidate("null")).isNull();
        assertThat(resolver.sanitizeAndValidate("")).isNull();
        assertThat(resolver.sanitizeAndValidate("  ")).isNull();
        assertThat(resolver.sanitizeAndValidate("999.999.999.999")).isNull();
        assertThat(resolver.sanitizeAndValidate("a".repeat(100))).isNull();
    }

    @Test
    void acceptsValidIpv4AndStripsPort() {
        ClientIpResolver resolver = new ClientIpResolver(true);

        assertThat(resolver.sanitizeAndValidate("203.0.113.10")).isEqualTo("203.0.113.10");
        assertThat(resolver.sanitizeAndValidate("203.0.113.10:8443")).isEqualTo("203.0.113.10");
    }

    @Test
    void acceptsValidIpv6AndStripsBrackets() {
        ClientIpResolver resolver = new ClientIpResolver(true);

        assertThat(resolver.sanitizeAndValidate("2001:db8::1")).isEqualTo("2001:db8::1");
        assertThat(resolver.sanitizeAndValidate("[2001:db8::1]")).isEqualTo("2001:db8::1");
    }

    @Test
    void resolveFromHttpServletRequestWhenTrusted() {
        ClientIpResolver resolver = new ClientIpResolver(true);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.9");
        request.addHeader(ClientIpResolver.FORWARDED_FOR_HEADER, "203.0.113.10, 10.0.0.2");

        assertThat(resolver.resolve(request)).isEqualTo("203.0.113.10");
    }

    @Test
    void nullRequestReturnsNull() {
        assertThat(new ClientIpResolver(false).resolve((jakarta.servlet.http.HttpServletRequest) null))
                .isNull();
    }
}
