package com.ikal.ops;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

class IkalOpsApplicationTest {

    @Test
    void applicationClassIsSpringBootEntryPoint() throws NoSuchMethodException {
        assertThat(IkalOpsApplication.class.getAnnotation(SpringBootApplication.class)).isNotNull();
        assertThat(IkalOpsApplication.class.getMethod("main", String[].class)).isNotNull();
        assertThat(IkalOpsApplication.class.getPackageName()).isEqualTo("com.ikal.ops");
    }
}
