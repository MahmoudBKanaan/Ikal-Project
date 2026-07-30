package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.content.dto.PublicContentBlockResponse;
import com.ikal.ops.content.dto.PublicLegalDocumentResponse;
import com.ikal.ops.content.dto.PublicPageResponse;
import com.ikal.ops.menu.dto.PublicBrandResponse;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class PublicCodePreferredOverInternalIdTest {

    @Test
    void publicBrandUsesBrandCodeWithoutInternalBrandId() {
        assertThat(componentNames(PublicBrandResponse.class))
                .contains("brandCode")
                .doesNotContain("id");
    }

    @Test
    void publicContentUsesStableKeysWithoutRedundantInternalIds() {
        assertThat(componentNames(PublicPageResponse.class))
                .contains("slug")
                .doesNotContain("id");
        assertThat(componentNames(PublicContentBlockResponse.class))
                .contains("blockKey")
                .doesNotContain("id");
        assertThat(componentNames(PublicLegalDocumentResponse.class))
                .contains("type", "version")
                .doesNotContain("id");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName())
                .toArray(String[]::new);
    }
}
