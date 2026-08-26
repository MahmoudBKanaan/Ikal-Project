package com.ikal.ops.menu.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.domain.ModifierGroupStatus;
import com.ikal.ops.menu.domain.ModifierStatus;
import com.ikal.ops.menu.domain.SpecificationType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MenuManagementBilingualSerializationTest {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();
    private static final String ENGLISH_NAME = "Premium selection";
    private static final String ARABIC_NAME =
            "\u0627\u0644\u062e\u064a\u0627\u0631 \u0627\u0644\u0641\u0627\u062e\u0631";

    @Test
    void serializesEnglishAndArabicNamesForAllManagementCatalogResponses() {
        UUID parentId = UUID.randomUUID();

        assertBilingualName(new MenuResponse(
                UUID.randomUUID(), parentId, ENGLISH_NAME, ARABIC_NAME, MenuStatus.ACTIVE));
        assertBilingualName(new MenuCategoryResponse(
                UUID.randomUUID(), parentId, null, ENGLISH_NAME, ARABIC_NAME,
                1, MenuCategoryStatus.ACTIVE));
        assertBilingualName(new ModifierGroupResponse(
                UUID.randomUUID(), parentId, ENGLISH_NAME, ARABIC_NAME,
                false, 0, 2, ModifierGroupStatus.ACTIVE));
        assertBilingualName(new ModifierResponse(
                UUID.randomUUID(), parentId, ENGLISH_NAME, ARABIC_NAME,
                new BigDecimal("2.0000"), ModifierStatus.ACTIVE));
        assertBilingualName(new ItemSpecificationResponse(
                UUID.randomUUID(), parentId, ENGLISH_NAME, ARABIC_NAME,
                SpecificationType.SIZE, true));
        assertBilingualName(new ItemSpecificationOptionResponse(
                UUID.randomUUID(), parentId, ENGLISH_NAME, ARABIC_NAME,
                BigDecimal.ZERO, 1, true));
    }

    @Test
    void serializesBothNamesAndDescriptionsForManagementMenuItems() {
        MenuItemResponse response = new MenuItemResponse(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), null, ENGLISH_NAME, ARABIC_NAME,
                "Premium description", "\u0648\u0635\u0641 \u0641\u0627\u062e\u0631", null, 10, null,
                MenuItemStatus.ACTIVE);

        JsonNode json = OBJECT_MAPPER.valueToTree(response);

        assertThat(json.path("displayNameEn").asText()).isEqualTo(ENGLISH_NAME);
        assertThat(json.path("displayNameAr").asText()).isEqualTo(ARABIC_NAME);
        assertThat(json.path("descriptionEn").asText()).isEqualTo("Premium description");
        assertThat(json.path("descriptionAr").asText()).isEqualTo("\u0648\u0635\u0641 \u0641\u0627\u062e\u0631");
    }

    @Test
    void serializesBothUnavailableReasonsForManagementAvailabilityResponse() {
        BranchAvailabilityResponse response = new BranchAvailabilityResponse(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, false,
                "Sold out", "\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646", Instant.now());

        JsonNode json = OBJECT_MAPPER.valueToTree(response);

        assertThat(json.path("unavailableReasonEn").asText()).isEqualTo("Sold out");
        assertThat(json.path("unavailableReasonAr").asText())
                .isEqualTo("\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646");
    }

    private static void assertBilingualName(Object response) {
        JsonNode json = OBJECT_MAPPER.valueToTree(response);
        assertThat(json.path("nameEn").asText()).isEqualTo(ENGLISH_NAME);
        assertThat(json.path("nameAr").asText()).isEqualTo(ARABIC_NAME);
    }
}
