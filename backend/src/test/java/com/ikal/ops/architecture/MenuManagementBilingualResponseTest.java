package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.dto.BranchAvailabilityResponse;
import com.ikal.ops.menu.dto.ItemSpecificationOptionResponse;
import com.ikal.ops.menu.dto.ItemSpecificationResponse;
import com.ikal.ops.menu.dto.MenuCategoryResponse;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.MenuResponse;
import com.ikal.ops.menu.dto.ModifierGroupResponse;
import com.ikal.ops.menu.dto.ModifierResponse;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class MenuManagementBilingualResponseTest {

    @Test
    void menuAndCategoryResponsesExposeEnglishAndArabicNames() {
        assertComponents(MenuResponse.class, "nameEn", "nameAr");
        assertComponents(MenuCategoryResponse.class, "nameEn", "nameAr");
    }

    @Test
    void menuItemResponsesExposeEnglishAndArabicPresentation() {
        assertComponents(
                MenuItemResponse.class,
                "displayNameEn",
                "displayNameAr",
                "descriptionEn",
                "descriptionAr");
    }

    @Test
    void modifierAndSpecificationResponsesExposeBilingualNames() {
        assertComponents(ModifierGroupResponse.class, "nameEn", "nameAr");
        assertComponents(ModifierResponse.class, "nameEn", "nameAr");
        assertComponents(ItemSpecificationResponse.class, "nameEn", "nameAr");
        assertComponents(ItemSpecificationOptionResponse.class, "nameEn", "nameAr");
    }

    @Test
    void unavailableReasonsAreReturnedInBothLanguages() {
        assertComponents(
                BranchAvailabilityResponse.class,
                "unavailableReasonEn",
                "unavailableReasonAr");
    }

    private static void assertComponents(Class<? extends Record> type, String... expected) {
        Set<String> components = Arrays.stream(type.getRecordComponents())
                .map(RecordComponent::getName)
                .collect(Collectors.toSet());
        assertThat(components).as(type.getSimpleName()).contains(expected);
    }
}
