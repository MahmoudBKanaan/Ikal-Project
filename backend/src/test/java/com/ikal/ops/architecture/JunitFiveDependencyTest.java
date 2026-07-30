package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JunitFiveDependencyTest {

    @Test
    @DisplayName("JUnit Jupiter is available for unit and integration tests")
    void junitJupiterApiIsAvailable() {
        assertThat(Test.class.getPackageName()).isEqualTo("org.junit.jupiter.api");
        assertThat(DisplayName.class.getPackageName()).isEqualTo("org.junit.jupiter.api");
    }
}
