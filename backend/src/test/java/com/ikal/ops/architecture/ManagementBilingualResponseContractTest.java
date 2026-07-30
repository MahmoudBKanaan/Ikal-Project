package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class ManagementBilingualResponseContractTest {
    private static final List<String> MANAGEMENT_RESPONSE_SOURCES = List.of(
            "brand/dto/BrandResponse.java",
            "menu/dto/MenuResponse.java",
            "menu/dto/MenuCategoryResponse.java",
            "menu/dto/MenuItemResponse.java",
            "menu/dto/ModifierGroupResponse.java",
            "menu/dto/ModifierResponse.java",
            "product/dto/ProductResponse.java",
            "product/dto/ProductCategoryResponse.java",
            "product/dto/ProductVariantResponse.java",
            "organization/dto/CompanyResponse.java",
            "organization/dto/DepartmentResponse.java",
            "organization/dto/CostCenterResponse.java",
            "outlet/dto/OutletResponse.java",
            "kitchen/dto/KitchenResponse.java",
            "content/dto/ContentManagementDtos.java",
            "recruitment/dto/JobPostManagementResponse.java",
            "hr/dto/EmployeeResponse.java",
            "hr/dto/EmployeeSummary.java",
            "notification/dto/NotificationTemplateManagementDtos.java",
            "order/dto/ManagementOrderItemDetail.java",
            "order/dto/ManagementOrderItemModifierDetail.java");

    @Test
    void managementTextFieldsAlwaysExposeEnglishAndArabicPairs() throws Exception {
        for (String relativePath : MANAGEMENT_RESPONSE_SOURCES) {
            String source = source(relativePath);
            assertPair(source, relativePath, "nameEn", "nameAr");
            assertPair(source, relativePath, "displayNameEn", "displayNameAr");
            assertPair(source, relativePath, "titleEn", "titleAr");
            assertPair(source, relativePath, "descriptionEn", "descriptionAr");
            assertPair(source, relativePath, "requirementsEn", "requirementsAr");
            assertPair(source, relativePath, "contentEn", "contentAr");
            assertPair(source, relativePath, "bodyEn", "bodyAr");
            assertPair(source, relativePath, "fullNameEn", "fullNameAr");
            assertPair(source, relativePath, "messageEn", "messageAr");
            assertPair(source, relativePath, "addressEn", "addressAr");
        }
    }

    private static void assertPair(
            String source, String relativePath, String english, String arabic) {
        boolean hasEnglish = source.contains(english);
        boolean hasArabic = source.contains(arabic);
        assertThat(hasEnglish)
                .as(relativePath + " must pair " + english + " with " + arabic)
                .isEqualTo(hasArabic);
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
