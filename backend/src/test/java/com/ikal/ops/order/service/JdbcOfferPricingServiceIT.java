package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.support.BaseIntegrationTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class JdbcOfferPricingServiceIT extends BaseIntegrationTest {
    private JdbcTemplate jdbc;
    private JdbcOfferPricingService service;
    private UUID companyId;
    private UUID brandId;
    private UUID channelId;
    private CurrentUser user;

    @BeforeEach
    void setUp() {
        Flyway flyway = Flyway.configure().dataSource(
                        postgresJdbcUrl(), postgresUsername(), postgresPassword())
                .locations("classpath:db/migration").cleanDisabled(false).load();
        flyway.clean();
        flyway.migrate();
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setUrl(postgresJdbcUrl());
        dataSource.setUsername(postgresUsername());
        dataSource.setPassword(postgresPassword());
        jdbc = new JdbcTemplate(dataSource);
        service = new JdbcOfferPricingService(jdbc);
        brandId = jdbc.queryForObject(
                "SELECT id FROM brands WHERE brand_code = 'LUQMA'", UUID.class);
        companyId = jdbc.queryForObject(
                "SELECT ikal_company_id FROM brands WHERE id = ?", UUID.class, brandId);
        channelId = jdbc.queryForObject(
                "SELECT id FROM sales_channels ORDER BY id LIMIT 1", UUID.class);
        user = new CurrentUser(UUID.randomUUID(), companyId, "offer-test", Set.of(), Set.of());
    }

    @Test
    void evaluatesSelectedPublishedOfferAndRejectsUnknownSelection() {
        UUID itemId = UUID.randomUUID();
        CreateOrderCommand command = new CreateOrderCommand(brandId, null, channelId, null,
                "OFFER-QUOTE", OrderType.PICKUP, null,
                List.of(new CreateOrderItemCommand(itemId, 1, List.of(), List.of())));
        ServerPricedOrderItem line = new ServerPricedOrderItem(new BigDecimal("100.0000"),
                List.of(), List.of(), 1);
        OrderPricingRequest request = new OrderPricingRequest(companyId, command, user,
                LocalDate.now(), List.of(), null,
                new ServerResolvedTaxRule(BigDecimal.ZERO, false), "LUQMA_MEAL_28");

        var applied = service.evaluate(request, List.of(line), new BigDecimal("100.0000"));

        assertThat(applied).singleElement().satisfies(offer -> {
            assertThat(offer.code()).isEqualTo("LUQMA_MEAL_28");
            assertThat(offer.discountAmount()).isEqualByComparingTo("10.0000");
            assertThat(offer.explanationEn()).contains("Luqma meal offer");
        });

        OrderPricingRequest unknown = new OrderPricingRequest(companyId, command, user,
                LocalDate.now(), List.of(), null,
                new ServerResolvedTaxRule(BigDecimal.ZERO, false), "NOT_AN_OFFER");
        assertThatThrownBy(() -> service.evaluate(
                unknown, List.of(line), new BigDecimal("100.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected offer is unavailable or not eligible");
    }

    @Test
    void rejectsSelectedOfferBelowMinimumSubtotalAndLeavesAutomaticOffersUnapplied() {
        UUID itemId = UUID.randomUUID();
        var command = command(itemId);
        var line = new ServerPricedOrderItem(new BigDecimal("20.0000"), List.of(), List.of(), 1);

        assertThatThrownBy(() -> service.evaluate(
                request(command, "LUQMA_MEAL_28"), List.of(line), new BigDecimal("20.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected offer is unavailable or not eligible");

        assertThat(service.evaluate(request(command, null), List.of(line), new BigDecimal("100.0000")))
                .isEmpty();
    }

    @Test
    void appliesItemScopedFixedAmountOnlyToMatchingLinesAndStacksCombinableOffers() {
        UUID wrapId = insertMenuItem();
        UUID drinkId = insertMenuItem();
        insertOffer("WRAP_5", "FIXED_AMOUNT", new BigDecimal("5.0000"), wrapId, 5, true, true);
        insertOffer("ORDER_3", "FIXED_AMOUNT", new BigDecimal("3.0000"), (UUID) null, 10, true, true);
        CreateOrderCommand command = new CreateOrderCommand(brandId, null, channelId, null,
                "OFFER-STACK", OrderType.PICKUP, null,
                List.of(new CreateOrderItemCommand(wrapId, 1, List.of(), List.of()),
                        new CreateOrderItemCommand(drinkId, 1, List.of(), List.of())));
        List<ServerPricedOrderItem> lines = List.of(
                new ServerPricedOrderItem(new BigDecimal("26.0000"), List.of(), List.of(), 1),
                new ServerPricedOrderItem(new BigDecimal("10.0000"), List.of(), List.of(), 1));

        var applied = service.evaluate(request(command, null), lines, new BigDecimal("36.0000"));

        assertThat(applied).extracting(offer -> offer.code())
                .containsExactly("WRAP_5", "ORDER_3");
        assertThat(applied.get(0).discountAmount()).isEqualByComparingTo("5.0000");
        assertThat(applied.get(1).discountAmount()).isEqualByComparingTo("3.0000");
    }

    @Test
    void appliesOneCampaignAcrossEverySelectedMenuItemAndExcludesOtherLines() {
        UUID wrapId = insertMenuItem();
        UUID drinkId = insertMenuItem();
        UUID dessertId = insertMenuItem();
        insertOffer("MEAL_ITEMS_10", "PERCENTAGE", new BigDecimal("10.0000"),
                List.of(wrapId, drinkId), 5, false, true);
        CreateOrderCommand command = new CreateOrderCommand(brandId, null, channelId, null,
                "OFFER-MULTI-ITEM", OrderType.PICKUP, null,
                List.of(new CreateOrderItemCommand(wrapId, 1, List.of(), List.of()),
                        new CreateOrderItemCommand(drinkId, 1, List.of(), List.of()),
                        new CreateOrderItemCommand(dessertId, 1, List.of(), List.of())));
        List<ServerPricedOrderItem> lines = List.of(
                new ServerPricedOrderItem(new BigDecimal("30.0000"), List.of(), List.of(), 1),
                new ServerPricedOrderItem(new BigDecimal("20.0000"), List.of(), List.of(), 1),
                new ServerPricedOrderItem(new BigDecimal("40.0000"), List.of(), List.of(), 1));

        var applied = service.evaluate(request(command, null), lines, new BigDecimal("90.0000"));

        assertThat(applied).singleElement().satisfies(offer ->
                assertThat(offer.discountAmount()).isEqualByComparingTo("5.0000"));
    }

    @Test
    void appliesFixedItemPriceAndRejectsANonCombinableExplicitSelection() {
        UUID wrapId = insertMenuItem();
        insertOffer("WRAP_21", "FIXED_ITEM_PRICE", new BigDecimal("21.0000"), wrapId,
                1, false, true);
        CreateOrderCommand command = new CreateOrderCommand(brandId, null, channelId, null,
                "OFFER-ITEM", OrderType.PICKUP, null,
                List.of(new CreateOrderItemCommand(wrapId, 2, List.of(), List.of())));
        ServerPricedOrderItem line = new ServerPricedOrderItem(
                new BigDecimal("26.0000"), List.of(), List.of(), 2);

        var applied = service.evaluate(
                request(command, "WRAP_21"), List.of(line), new BigDecimal("52.0000"));
        assertThat(applied).singleElement().satisfies(offer -> {
            assertThat(offer.code()).isEqualTo("WRAP_21");
            assertThat(offer.discountAmount()).isEqualByComparingTo("10.0000");
        });

        assertThatThrownBy(() -> service.evaluate(
                request(command, "LUQMA_MEAL_28"), List.of(line), new BigDecimal("52.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected offer cannot be combined with another offer");
    }

    private CreateOrderCommand command(UUID itemId) {
        return new CreateOrderCommand(brandId, null, channelId, null,
                "OFFER-QUOTE", OrderType.PICKUP, null,
                List.of(new CreateOrderItemCommand(itemId, 1, List.of(), List.of())));
    }

    private OrderPricingRequest request(CreateOrderCommand command, String offerCode) {
        return new OrderPricingRequest(companyId, command, user, LocalDate.now(), List.of(), null,
                new ServerResolvedTaxRule(BigDecimal.ZERO, false), offerCode);
    }

    private UUID insertMenuItem() {
        UUID menuId = jdbc.queryForObject("""
                INSERT INTO menus (brand_id, name_en, name_ar)
                VALUES (?, 'Offer menu', 'قائمة العروض')
                RETURNING id
                """, UUID.class, brandId);
        UUID categoryId = jdbc.queryForObject("""
                INSERT INTO menu_categories (menu_id, name_en, name_ar)
                VALUES (?, 'Offer category', 'فئة العروض')
                RETURNING id
                """, UUID.class, menuId);
        return jdbc.queryForObject("""
                INSERT INTO menu_items (
                    ikal_company_id, brand_id, menu_id, menu_category_id,
                    display_name_en, display_name_ar, description_en, description_ar,
                    estimated_prep_minutes, kitchen_routing_key)
                VALUES (?, ?, ?, ?, 'Wrap', 'راب', 'Wrap', 'راب', 8, 'GENERAL')
                RETURNING id
                """, UUID.class, companyId, brandId, menuId, categoryId);
    }

    private void insertOffer(String code, String type, BigDecimal value, UUID menuItemId,
            int priority, boolean combinable, boolean automatic) {
        insertOffer(code, type, value,
                menuItemId == null ? List.of() : List.of(menuItemId),
                priority, combinable, automatic);
    }

    private void insertOffer(String code, String type, BigDecimal value, List<UUID> menuItemIds,
            int priority, boolean combinable, boolean automatic) {
        UUID compatibilityItemId = menuItemIds.isEmpty() ? null : menuItemIds.getFirst();
        UUID offerId = jdbc.queryForObject("""
                INSERT INTO public_offers (
                    ikal_company_id, brand_id, code, title_en, title_ar,
                    description_en, description_ar, menu_item_id, starts_at, status,
                    discount_type, discount_value, minimum_subtotal, priority,
                    combinable, automatic_apply)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, now() - interval '1 day', 'PUBLISHED',
                        ?, ?, 0, ?, ?, ?)
                RETURNING id
                """, UUID.class, companyId, brandId, code, code, code, code, code, compatibilityItemId,
                type, value, priority, combinable, automatic);
        for (int index = 0; index < menuItemIds.size(); index++) {
            jdbc.update("""
                    INSERT INTO promotion_menu_items (promotion_id, menu_item_id, sort_order)
                    VALUES (?, ?, ?)
                    """, offerId, menuItemIds.get(index), index);
        }
    }
}
