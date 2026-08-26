package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class HeroImageDimensionsTest {
    @Test
    void readsTheCurrentWebpHeroDimensionsAndAcceptsItsRatio() throws IOException {
        byte[] content = Files.readAllBytes(Path.of("catalog/luqma/heroes/01.webp"));
        assertThat(HeroImageDimensions.inspect(content, "image/webp"))
                .isEqualTo(new HeroImageDimensions(4970, 2297));
    }

    @Test
    void rejectsPortraitAndGenericTwoToOneImagesThatDoNotMatchTheCurrentHero() {
        assertThatThrownBy(() -> new HeroImageDimensions(1000, 2000).requireCurrentAspectRatio())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new HeroImageDimensions(2000, 1000).requireCurrentAspectRatio())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("4970:2297");
    }
}
