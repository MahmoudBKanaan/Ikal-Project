package com.ikal.ops.file.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

class PrivateObjectStorageTest {

    @Test
    void defaultsToPrivateAccessWhenConfigurationIsOmitted() {
        assertThat(new ObjectStorageAccessProperties(null).access())
                .isEqualTo(ObjectStorageAccess.PRIVATE);
        assertThat(ObjectStorageAccess.values()).containsExactly(ObjectStorageAccess.PRIVATE);
    }

    @Test
    void storagePortExposesPrivateWritesOnly() {
        assertThat(PrivateObjectStorage.class.getDeclaredMethods())
                .extracting(Method::getName)
                .containsExactlyInAnyOrder("storePrivate", "deletePrivate")
                .noneMatch(name -> name.toLowerCase(java.util.Locale.ROOT).contains("public"));
    }
}
