package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.support.BaseIntegrationTest;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class PublicOfferServiceIT extends BaseIntegrationTest {
    private JdbcTemplate jdbc;
    private PublicOfferService service;

    @BeforeEach
    void setUp() {
        Flyway flyway = Flyway.configure()
                .dataSource(postgresJdbcUrl(), postgresUsername(), postgresPassword())
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load();
        flyway.clean();
        flyway.migrate();

        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setUrl(postgresJdbcUrl());
        dataSource.setUsername(postgresUsername());
        dataSource.setPassword(postgresPassword());
        jdbc = new JdbcTemplate(dataSource);
        service = new PublicOfferService(jdbc);
    }

    @Test
    void returnsUniversalAndApplicableOffersButExcludesOtherItemOffers() {
        UUID brandId = jdbc.queryForObject(
                "SELECT id FROM brands WHERE brand_code = 'LUQMA'", UUID.class);
        UUID companyId = jdbc.queryForObject(
                "SELECT ikal_company_id FROM brands WHERE id = ?", UUID.class, brandId);
        List<UUID> items = createMenuItems(companyId, brandId);
        insertOffer(companyId, brandId, "TEST_UNIVERSAL", List.of());
        insertOffer(companyId, brandId, "TEST_APPLICABLE", items.get(0));
        insertOffer(companyId, brandId, "TEST_OTHER_ITEM", items.get(1));
        insertOffer(companyId, brandId, "TEST_MULTI_ITEM", items);

        var result = service.list(
                "LUQMA", PaginationRequest.of(0, 100), "en", List.of(items.get(0)));

        assertThat(result.content()).extracting(offer -> offer.code())
                .contains("TEST_UNIVERSAL", "TEST_APPLICABLE", "TEST_MULTI_ITEM")
                .doesNotContain("TEST_OTHER_ITEM");
        assertThat(result.content().stream()
                .filter(offer -> offer.code().equals("TEST_MULTI_ITEM"))
                .findFirst().orElseThrow().menuItemIds()).containsExactlyElementsOf(items);
        assertThat(result.totalElements()).isEqualTo(result.content().size());
    }

    private void insertOffer(UUID companyId, UUID brandId, String code, UUID menuItemId) {
        insertOffer(companyId, brandId, code,
                menuItemId == null ? List.of() : List.of(menuItemId));
    }

    private void insertOffer(UUID companyId, UUID brandId, String code, List<UUID> menuItemIds) {
        UUID compatibilityItemId = menuItemIds.isEmpty() ? null : menuItemIds.getFirst();
        UUID offerId = jdbc.queryForObject("""
                INSERT INTO public_offers (
                    ikal_company_id, brand_id, code, title_en, title_ar,
                    description_en, description_ar, menu_item_id, starts_at, status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, now() - interval '1 day', 'PUBLISHED')
                RETURNING id
                """, UUID.class, companyId, brandId, code, code, code, code, code,
                compatibilityItemId);
        for (int index = 0; index < menuItemIds.size(); index++) {
            jdbc.update("""
                    INSERT INTO promotion_menu_items (promotion_id, menu_item_id, sort_order)
                    VALUES (?, ?, ?)
                    """, offerId, menuItemIds.get(index), index);
        }
    }

    private List<UUID> createMenuItems(UUID companyId, UUID brandId) {
        UUID menuId = jdbc.queryForObject("""
                INSERT INTO menus (brand_id, name_en, name_ar)
                VALUES (?, 'Eligibility menu', 'قائمة الأهلية')
                RETURNING id
                """, UUID.class, brandId);
        UUID categoryId = jdbc.queryForObject("""
                INSERT INTO menu_categories (menu_id, name_en, name_ar)
                VALUES (?, 'Eligibility category', 'فئة الأهلية')
                RETURNING id
                """, UUID.class, menuId);
        UUID first = insertMenuItem(companyId, brandId, menuId, categoryId, "First item");
        UUID second = insertMenuItem(companyId, brandId, menuId, categoryId, "Second item");
        return List.of(first, second);
    }

    private UUID insertMenuItem(
            UUID companyId, UUID brandId, UUID menuId, UUID categoryId, String name) {
        return jdbc.queryForObject("""
                INSERT INTO menu_items (
                    ikal_company_id, brand_id, menu_id, menu_category_id,
                    display_name_en, display_name_ar, description_en, description_ar,
                    estimated_prep_minutes, kitchen_routing_key
                ) VALUES (?, ?, ?, ?, ?, ?, 'Test description', 'وصف اختباري', 5, 'GENERAL')
                RETURNING id
                """, UUID.class, companyId, brandId, menuId, categoryId, name, name);
    }
}
