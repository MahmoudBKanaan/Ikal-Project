package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.DispatcherServlet;

class SpringWebDependencyTest {

    @Test
    void springWebMvcIsAvailableForRestApiLayer() {
        assertThat(DispatcherServlet.class.getName()).isEqualTo("org.springframework.web.servlet.DispatcherServlet");
        assertThat(RestController.class.getName()).isEqualTo("org.springframework.web.bind.annotation.RestController");
    }
}
