package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ItemSpecificationTest {

    @Test
    void createsRequiredBilingualSpecification() {
        UUID menuItemId = UUID.randomUUID();
        ItemSpecification specification = new ItemSpecification(
                menuItemId,
                "  Choose size  ",
                "  \u0627\u062e\u062a\u0631 \u0627\u0644\u062d\u062c\u0645  ",
                SpecificationType.SIZE,
                true);

        assertThat(specification.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(specification.getNameEn()).isEqualTo("Choose size");
        assertThat(specification.getNameAr()).isEqualTo("\u0627\u062e\u062a\u0631 \u0627\u0644\u062d\u062c\u0645");
        assertThat(specification.getType()).isEqualTo(SpecificationType.SIZE);
        assertThat(specification.isRequired()).isTrue();
    }

    @Test
    void supportsMetadataChanges() {
        ItemSpecification specification = new ItemSpecification(
                UUID.randomUUID(),
                "Bread",
                "\u0627\u0644\u062e\u0628\u0632",
                SpecificationType.BREAD_TYPE,
                false);

        specification.rename("Choose bread", "\u0627\u062e\u062a\u0631 \u0627\u0644\u062e\u0628\u0632");
        specification.changeType(SpecificationType.RICE_TYPE);
        specification.changeRequired(true);

        assertThat(specification.getNameEn()).isEqualTo("Choose bread");
        assertThat(specification.getType()).isEqualTo(SpecificationType.RICE_TYPE);
        assertThat(specification.isRequired()).isTrue();
    }

    @Test
    void rejectsMissingOwnershipNamesAndType() {
        UUID id = UUID.randomUUID();

        assertThatThrownBy(() -> new ItemSpecification(
                        null, "Size", "Size Arabic", SpecificationType.SIZE, true))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("menuItemId is required");
        assertThatThrownBy(() -> new ItemSpecification(
                        id, " ", "Size Arabic", SpecificationType.SIZE, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new ItemSpecification(id, "Size", "Size Arabic", null, true))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("type is required");
    }

    @Test
    void exposesOnlySkbSpecificationTypes() {
        assertThat(SpecificationType.values()).containsExactly(
                SpecificationType.SIZE,
                SpecificationType.BREAD_TYPE,
                SpecificationType.MEAT_TYPE,
                SpecificationType.RICE_TYPE,
                SpecificationType.SWEETNESS_LEVEL,
                SpecificationType.TEMPERATURE);
    }
}
