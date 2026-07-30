package com.ikal.ops.common.context;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Unit tests for safe user-agent capture (SKB §15.5).
 *
 * <p><strong>Add safe user-agent capture.</strong>
 */
@Tag("unit")
class UserAgentCaptureTest {

    private final UserAgentCapture capture = new UserAgentCapture();

    @Test
    void capturesNormalUserAgent() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(UserAgentCapture.USER_AGENT_HEADER, "Ikal-Test-Client/1.0");

        assertThat(capture.capture(request)).isEqualTo("Ikal-Test-Client/1.0");
    }

    @Test
    void returnsNullWhenHeaderMissingOrBlank() {
        assertThat(capture.capture(new MockHttpServletRequest())).isNull();
        assertThat(capture.sanitize(null)).isNull();
        assertThat(capture.sanitize("")).isNull();
        assertThat(capture.sanitize("   ")).isNull();
        assertThat(capture.sanitize("\r\n\t")).isNull();
    }

    @Test
    void stripsControlCharactersToPreventLogInjection() {
        assertThat(capture.sanitize("Mozilla/5.0\r\nX-Injected: evil"))
                .isEqualTo("Mozilla/5.0X-Injected: evil");
        assertThat(capture.sanitize("Agent\u0000WithNull")).isEqualTo("AgentWithNull");
        assertThat(capture.sanitize("A\tB\nC")).isEqualTo("ABC");
    }

    @Test
    void collapsesWhitespaceAndTrims() {
        assertThat(capture.sanitize("  Foo   Bar  ")).isEqualTo("Foo Bar");
        assertThat(capture.sanitize("Foo\u00A0\u00A0Bar")).isEqualTo("Foo Bar");
    }

    @Test
    void truncatesToMaxLength() {
        String longUa = "A".repeat(UserAgentCapture.MAX_USER_AGENT_LENGTH + 100);

        String sanitized = capture.sanitize(longUa);

        assertThat(sanitized).hasSize(UserAgentCapture.MAX_USER_AGENT_LENGTH);
        assertThat(sanitized).isEqualTo("A".repeat(UserAgentCapture.MAX_USER_AGENT_LENGTH));
    }

    @Test
    void maxLengthConstantIs512() {
        assertThat(UserAgentCapture.MAX_USER_AGENT_LENGTH).isEqualTo(512);
    }

    @Test
    void nullRequestReturnsNull() {
        assertThat(capture.capture(null)).isNull();
    }

    @Test
    void preservesArabicAndNormalPrintableText() {
        assertThat(capture.sanitize("Ikal App 1.0 (عربي)")).isEqualTo("Ikal App 1.0 (عربي)");
    }
}
