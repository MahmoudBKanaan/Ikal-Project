package com.ikal.ops.complaint.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ComplaintCategoryTest {

    @Test
    void definesControlledOperationalCategories() {
        assertThat(ComplaintCategory.values()).extracting(Enum::name).containsExactly(
                "FOOD_QUALITY", "ORDER_ACCURACY", "DELIVERY", "SERVICE",
                "PAYMENT", "REFUND", "OTHER");
    }

    @Test
    void parsesTrimmedCaseInsensitiveApiValuesAndCommonSeparators() {
        assertThat(ComplaintCategory.fromApiValue(" food_quality "))
                .isEqualTo(ComplaintCategory.FOOD_QUALITY);
        assertThat(ComplaintCategory.fromApiValue("ORDER-ACCURACY"))
                .isEqualTo(ComplaintCategory.ORDER_ACCURACY);
        assertThat(ComplaintCategory.fromApiValue("food quality"))
                .isEqualTo(ComplaintCategory.FOOD_QUALITY);
    }

    @Test
    void rejectsMissingAndUnknownCategoriesWithControlledErrors() {
        assertThatThrownBy(() -> ComplaintCategory.fromApiValue(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("category is required");
        assertThatThrownBy(() -> ComplaintCategory.fromApiValue("billing-secret"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("unsupported complaint category");
    }

    @Test
    void jacksonUsesTheControlledApiParser() throws Exception {
        Method parser = ComplaintCategory.class.getMethod("fromApiValue", String.class);
        JsonCreator creator = parser.getAnnotation(JsonCreator.class);

        assertThat(creator).isNotNull();
        assertThat(creator.mode()).isEqualTo(JsonCreator.Mode.DELEGATING);
    }
}
