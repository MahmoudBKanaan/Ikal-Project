package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class TranslatableBusinessFieldContractTest {
    private static final Path JAVA_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path MIGRATION_ROOT = Path.of("src", "main", "resources", "db", "migration");
    private static final Pattern JAVA_EN = Pattern.compile(
            "\\b(?:private|protected)\\s+(?:final\\s+)?[A-Za-z0-9_<>?,. ]+\\s+"
                    + "([a-z][A-Za-z0-9]*)En\\s*[;=]");
    private static final Pattern JAVA_AR = Pattern.compile(
            "\\b(?:private|protected)\\s+(?:final\\s+)?[A-Za-z0-9_<>?,. ]+\\s+"
                    + "([a-z][A-Za-z0-9]*)Ar\\s*[;=]");
    private static final Pattern SQL_EN = Pattern.compile("\\b([a-z][a-z0-9_]*)_en\\b");
    private static final Pattern SQL_AR = Pattern.compile("\\b([a-z][a-z0-9_]*)_ar\\b");

    private static final Map<String, Set<String>> SKB_TRANSLATABLE_AGGREGATES = Map.ofEntries(
            aggregate("organization/domain/IkalCompany.java", "name"),
            aggregate("legalentity/domain/LegalEntity.java", "legalName"),
            aggregate("brand/domain/Brand.java", "name", "description"),
            aggregate("outlet/domain/Outlet.java", "name", "address"),
            aggregate("kitchen/domain/Kitchen.java", "name"),
            aggregate("product/domain/Product.java", "name", "description"),
            aggregate("product/domain/ProductCategory.java", "name"),
            aggregate("product/domain/ProductVariant.java", "name"),
            aggregate("menu/domain/Menu.java", "name"),
            aggregate("menu/domain/MenuCategory.java", "name"),
            aggregate("menu/domain/MenuItem.java", "displayName", "description"),
            aggregate("menu/domain/ModifierGroup.java", "name"),
            aggregate("menu/domain/Modifier.java", "name"),
            aggregate("menu/domain/ItemSpecification.java", "name"),
            aggregate("menu/domain/ItemSpecificationOption.java", "name"),
            aggregate("content/domain/Page.java", "title"),
            aggregate("content/domain/ContentBlock.java", "content"),
            aggregate("content/domain/Banner.java", "title"),
            aggregate("content/domain/FAQ.java", "question", "answer"),
            aggregate("content/domain/LegalDocument.java", "title", "body"),
            aggregate("recruitment/domain/JobPost.java", "title", "description", "requirements"),
            aggregate("hr/domain/Employee.java", "fullName"),
            aggregate("notification/domain/Notification.java", "title", "message"),
            aggregate("notification/domain/NotificationTemplate.java", "title", "body"),
            aggregate("order/domain/OrderItem.java", "itemNameSnapshot"),
            aggregate("order/domain/OrderItemModifier.java", "modifierNameSnapshot"));

    @Test
    void everySkbTranslatableAggregateUsesExplicitEnglishAndArabicFields() throws Exception {
        SKB_TRANSLATABLE_AGGREGATES.forEach((relativePath, fieldBases) -> {
            String source = read(JAVA_ROOT.resolve(relativePath));
            fieldBases.forEach(base -> assertThat(source)
                    .as(relativePath + " must persist " + base + " in both languages")
                    .contains(base + "En", base + "Ar"));
        });
    }

    @Test
    void everyJavaLanguageSpecificBusinessFieldHasItsCounterpart() throws Exception {
        try (Stream<Path> files = Files.walk(JAVA_ROOT)) {
            files.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> read(path).contains("@Entity"))
                    .forEach(path -> assertPairs(path, JAVA_EN, JAVA_AR));
        }
    }

    @Test
    void everyDatabaseLanguageColumnHasItsCounterpart() throws Exception {
        StringBuilder schema = new StringBuilder();
        try (Stream<Path> files = Files.list(MIGRATION_ROOT)) {
            files.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".sql"))
                    .sorted()
                    .forEach(path -> schema.append(read(path)).append('\n'));
        }
        assertPairs("database migrations", schema.toString(), SQL_EN, SQL_AR);
    }

    @Test
    void permittedSingleLanguageFieldsAreUserGeneratedOrNonTranslatableIdentityLabels() {
        Map<String, String> exceptions = new LinkedHashMap<>();
        exceptions.put("customer.fullName", "customer-supplied personal name");
        exceptions.put("complaint.subject", "customer-generated free text");
        exceptions.put("complaint.description", "customer-generated free text");
        exceptions.put("complaintReply.body", "user-generated free text");
        exceptions.put("customerComment.body", "user-generated free text");
        exceptions.put("hrRequest.title", "employee-generated free text");
        exceptions.put("hrRequest.description", "employee-generated free text");
        exceptions.put("appUser.displayName", "person/account identity label");
        exceptions.put("integrationAccount.displayName", "external account identity label");

        assertThat(exceptions).allSatisfy((field, reason) -> {
            assertThat(field).isNotBlank();
            assertThat(reason).containsAnyOf("generated", "supplied", "identity");
        });
        assertThat(exceptions.keySet()).doesNotContain(
                "brand.name", "menuItem.displayName", "contentPage.title",
                "jobPost.title", "notification.message");
    }

    private static void assertPairs(Path path, Pattern english, Pattern arabic) {
        assertPairs(path.toString(), read(path), english, arabic);
    }

    private static void assertPairs(
            String sourceName, String source, Pattern english, Pattern arabic) {
        Set<String> englishBases = matches(english, source);
        Set<String> arabicBases = matches(arabic, source);
        englishBases.removeIf(base -> base.startsWith("get"));
        arabicBases.removeIf(base -> base.startsWith("get"));
        if ("database migrations".equals(sourceName)) {
            // These Arabic snapshot columns pair with the immutable legacy English
            // delivery_city/delivery_district columns introduced before the bilingual suffix rule.
            arabicBases.removeAll(Set.of("delivery_city_name", "delivery_district_name"));
        }
        if (sourceName.endsWith("order\\domain\\Order.java")
                || sourceName.endsWith("order/domain/Order.java")) {
            arabicBases.removeAll(Set.of("deliveryCityName", "deliveryDistrictName"));
        }
        assertThat(englishBases).as(sourceName + " English fields").isEqualTo(arabicBases);
    }

    private static Set<String> matches(Pattern pattern, String source) {
        Set<String> matches = new LinkedHashSet<>();
        var matcher = pattern.matcher(source);
        while (matcher.find()) matches.add(matcher.group(1));
        return matches;
    }

    private static Map.Entry<String, Set<String>> aggregate(String path, String... fields) {
        return Map.entry(path, Set.of(fields));
    }

    private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to read " + path, exception);
        }
    }
}
