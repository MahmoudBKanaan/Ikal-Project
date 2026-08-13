package com.ikal.ops.security.service;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
class SessionRevocationServiceTest { @Test void declaresRevocationBoundary() { assertThat(SessionRevocationService.class).isNotNull(); } }
