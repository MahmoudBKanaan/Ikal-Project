package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.security.domain.AppUser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add normalized search columns where SKB v3 requires Arabic search.
 *
 * <p>SKB §8.6 — store originals for display; store {@code normalized_search_text} for search.
 */
@Tag("unit")
class NormalizedSearchColumnsTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V37 = MIGRATION_DIR.resolve("V37__add_normalized_search_columns.sql");
    private static final Path NAMING = Path.of("docs", "database", "DATABASE_NAMING_STANDARDS.md");
    private static final Path INDEXES = Path.of("docs", "database", "DATABASE_INDEXES_STRATEGY.md");
    private static final Path POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path BRAND =
            Path.of("src", "main", "java", "com", "ikal", "ops", "brand", "domain", "Brand.java");
    private static final Path APP_USER =
            Path.of("src", "main", "java", "com", "ikal", "ops", "security", "domain", "AppUser.java");

    @Test
    void should_shipV37NormalizedSearchColumnsMigration() throws IOException {
        String sql = Files.readString(V37, StandardCharsets.UTF_8);

        assertThat(V37).exists().isRegularFile();
        assertThat(sql)
                .contains("Add normalized search columns where SKB v3 requires Arabic search")
                .contains("normalized_search_text")
                .contains("normalized_phone_search_text")
                .contains("ALTER TABLE brands")
                .contains("ALTER TABLE app_users")
                .contains("ikal_normalize_arabic_search")
                .contains("ikal_normalize_phone_search")
                .contains("menu_items")
                .contains("Deferred tables");
    }

    @Test
    void sqlBackfillNormalizerRemovesTatweelForParityWithApplicationSearch() throws IOException {
        String sql = Files.readString(V37, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("Remove tatweel")
                .contains("replace(result")
                .contains("0640");
        assertThat(ArabicSearchNormalizer.normalizeForSearch("الـمـطـعـم"))
                .isEqualTo("المطعم");
    }

    @Test
    void sqlBackfillNormalizerRemovesOptionalArabicDiacritics() throws IOException {
        String sql = Files.readString(V37, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("Remove common tashkeel / diacritics")
                .contains("064B")
                .contains("065F")
                .contains("0670");
        assertThat(ArabicSearchNormalizer.normalizeForSearch("مُحَمَّدٌ"))
                .isEqualTo("محمد");
    }

    @Test
    void sqlPhoneOrderNormalizerMapsBothArabicNumeralFamiliesToWestern() throws IOException {
        String sql = Files.readString(V37, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("ikal_normalize_phone_search")
                .contains("Arabic-Indic digits")
                .contains("Extended Arabic-Indic")
                .contains("0660")
                .contains("0669")
                .contains("06F0")
                .contains("06F9")
                .contains("0123456789");
        assertThat(ArabicSearchNormalizer.normalizeForPhoneOrOrderSearch("١2۳"))
                .isEqualTo("123");
    }

    @Test
    void brandDomainMaintainsNormalizedSearchTextFromBilingualNames() {
        Brand brand = new Brand(
                UUID.randomUUID(),
                "CheesyPal",
                "تشيزي بال",
                "CHEESY",
                BrandType.RESTAURANT);

        assertThat(brand.getNormalizedSearchText()).isNotBlank();
        assertThat(brand.getNormalizedSearchText())
                .isEqualTo(ArabicSearchNormalizer.normalizeBilingualName("تشيزي بال", "CheesyPal"));

        brand.rename("Luqma", "لقمة");
        assertThat(brand.getNormalizedSearchText())
                .isEqualTo(ArabicSearchNormalizer.normalizeBilingualName("لقمة", "Luqma"));
    }

    @Test
    void appUserDomainMaintainsNormalizedNameAndPhoneSearchText() {
        AppUser user = new AppUser(
                UUID.randomUUID(),
                "user@example.com",
                "أحمد");

        assertThat(user.getNormalizedSearchText())
                .isEqualTo(ArabicSearchNormalizer.normalizeForSearch("أحمد"));

        user.changePhone("٠٥٠١٢٣٤٥٦٧");
        assertThat(user.getNormalizedPhoneSearchText())
                .isEqualTo(ArabicSearchNormalizer.normalizeForPhoneOrOrderSearch("٠٥٠١٢٣٤٥٦٧"));
        assertThat(user.getNormalizedPhoneSearchText()).contains("050");
    }

    @Test
    void normalizationNeverMutatesBrandDisplayTextOnCreateOrRename() {
        String enteredArabic = "إِكــال";
        Brand brand = new Brand(
                UUID.randomUUID(), "IKAL", enteredArabic, "IKAL", BrandType.RESTAURANT);

        assertThat(brand.getNameAr()).isEqualTo(enteredArabic);
        assertThat(brand.getNormalizedSearchText())
                .isEqualTo(ArabicSearchNormalizer.normalizeBilingualName(enteredArabic, "IKAL"))
                .contains("اكال")
                .doesNotContain("إِ", "ـ");

        String renamedArabic = "لُقــمة";
        brand.rename("Luqma", renamedArabic);

        assertThat(brand.getNameAr()).isEqualTo(renamedArabic);
        assertThat(brand.getNormalizedSearchText())
                .isEqualTo(ArabicSearchNormalizer.normalizeBilingualName(renamedArabic, "Luqma"))
                .contains("لقمه")
                .doesNotContain("ُ", "ـ");
    }

    @Test
    void normalizationNeverMutatesUserDisplayNameOrPhone() {
        String enteredName = "أَحــمد";
        String enteredPhone = "٠٥٠١٢٣٤٥٦٧";
        AppUser user = new AppUser(UUID.randomUUID(), "user@example.com", enteredName);
        user.changePhone(enteredPhone);

        assertThat(user.getDisplayName()).isEqualTo(enteredName);
        assertThat(user.getPhone()).isEqualTo(enteredPhone);
        assertThat(user.getNormalizedSearchText()).isEqualTo("احمد");
        assertThat(user.getNormalizedPhoneSearchText()).isEqualTo("0501234567");

        String changedName = "إِبــراهيم";
        user.changeDisplayName(changedName);

        assertThat(user.getDisplayName()).isEqualTo(changedName);
        assertThat(user.getNormalizedSearchText()).isEqualTo("ابراهيم");
    }

    @Test
    void domainEntitiesMapNormalizedSearchColumns() throws IOException {
        String brand = Files.readString(BRAND, StandardCharsets.UTF_8);
        String user = Files.readString(APP_USER, StandardCharsets.UTF_8);

        assertThat(brand)
                .contains("normalized_search_text")
                .contains("Add normalized search columns where SKB v3 requires Arabic search")
                .contains("ArabicSearchNormalizer");

        assertThat(user)
                .contains("normalized_search_text")
                .contains("normalized_phone_search_text")
                .contains("Add normalized search columns where SKB v3 requires Arabic search");
    }

    @Test
    void should_documentNormalizedSearchColumns() throws IOException {
        String naming = Files.readString(NAMING, StandardCharsets.UTF_8);
        String indexes = Files.readString(INDEXES, StandardCharsets.UTF_8);
        String policy = Files.readString(POLICY, StandardCharsets.UTF_8);

        assertThat(naming)
                .contains("Add normalized search columns where SKB v3 requires Arabic search")
                .contains("normalized_search_text")
                .contains("V37__add_normalized_search_columns.sql");

        assertThat(indexes)
                .contains("Add normalized search columns where SKB v3 requires Arabic search")
                .contains("V37__add_normalized_search_columns.sql")
                .contains("Add indexes on normalized search columns")
                .contains("V38");

        assertThat(policy)
                .contains("Add normalized search columns where SKB v3 requires Arabic search")
                .contains("V37__add_normalized_search_columns.sql")
                .contains("V38__add_indexes_on_normalized_search_columns.sql");
    }

    @Test
    void v37IsIdempotentAndNonDestructive() throws IOException {
        String sql = Files.readString(V37, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("ADD COLUMN IF NOT EXISTS")
                .contains("CREATE OR REPLACE FUNCTION")
                .doesNotContain("DROP TABLE")
                .doesNotContain("DROP COLUMN")
                .doesNotContain("TRUNCATE")
                .doesNotContain("DELETE FROM");
    }
}
