package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LoginProviderTest {

    @Test
    void definesExactlyTheSkbV3LoginProviders() {
        assertThat(LoginProvider.values())
                .containsExactly(
                        LoginProvider.LOCAL_PASSWORD,
                        LoginProvider.GOOGLE,
                        LoginProvider.APPLE,
                        LoginProvider.SAUDI_MOBILE,
                        LoginProvider.WHATSAPP_OTP);
    }
}
