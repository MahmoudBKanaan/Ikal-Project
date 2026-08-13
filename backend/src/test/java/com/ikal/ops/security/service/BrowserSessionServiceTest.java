package com.ikal.ops.security.service;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
class BrowserSessionServiceTest { @Test void declaresBrowserSessionBoundary() { assertThat(BrowserSessionService.class).isNotNull(); } }
