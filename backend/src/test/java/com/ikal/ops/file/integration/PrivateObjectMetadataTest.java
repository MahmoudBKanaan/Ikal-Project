package com.ikal.ops.file.integration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PrivateObjectMetadataTest {

    @Test
    void matchesDeclaredTypeAndSizeIgnoringParametersAndCase() {
        PrivateObjectMetadata actual = new PrivateObjectMetadata("IMAGE/JPEG; charset=UTF-8", 2048);

        assertThat(actual.matches("image/jpeg", 2048)).isTrue();
        assertThat(actual.matches("image/jpeg", 2047)).isFalse();
        assertThat(actual.matches("image/png", 2048)).isFalse();
    }
}
