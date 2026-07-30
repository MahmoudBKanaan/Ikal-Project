package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MenuItemPriceImplementationTest {
    private static final Path MENU_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops", "menu");
    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V76__create_menu_item_prices.sql");

    @Test
    void implementationAndMigrationMatchSkbSectionNineteenSeven() throws Exception {
        assertThat(MENU_ROOT.resolve("domain/MenuItemPrice.java")).exists();
        assertThat(MENU_ROOT.resolve("domain/PriceStatus.java")).exists();
        assertThat(MENU_ROOT.resolve("repository/MenuItemPriceRepository.java")).exists();
        assertThat(MENU_ROOT.resolve("dto/MenuItemPriceResponse.java")).exists();
        assertThat(MENU_ROOT.resolve("mapper/MenuItemPriceMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE menu_item_prices")
                .contains("menu_item_id UUID NOT NULL REFERENCES menu_items(id)")
                .contains("outlet_id UUID REFERENCES outlets(id)")
                .contains("sales_channel_id UUID REFERENCES sales_channels(id)")
                .contains("price NUMERIC(19, 4) NOT NULL")
                .contains("valid_to DATE")
                .contains("ck_menu_item_prices_valid_range");
    }
}
