package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuItemPrice;
import com.ikal.ops.menu.domain.PriceStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class MenuItemPriceMapperTest {
    private final MenuItemPriceMapper mapper = Mappers.getMapper(MenuItemPriceMapper.class);

    @Test
    void mapsAllSkbPriceFields() {
        UUID itemId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDate validFrom = LocalDate.of(2026, 7, 13);
        MenuItemPrice price = new MenuItemPrice(
                itemId,
                outletId,
                channelId,
                new BigDecimal("42.0000"),
                "SAR",
                true,
                validFrom,
                validFrom.plusMonths(1));

        var response = mapper.toResponse(price);

        assertThat(response.menuItemId()).isEqualTo(itemId);
        assertThat(response.outletId()).isEqualTo(outletId);
        assertThat(response.salesChannelId()).isEqualTo(channelId);
        assertThat(response.price()).isEqualByComparingTo("42.0000");
        assertThat(response.currency()).isEqualTo("SAR");
        assertThat(response.taxIncluded()).isTrue();
        assertThat(response.validFrom()).isEqualTo(validFrom);
        assertThat(response.status()).isEqualTo(PriceStatus.ACTIVE);
    }
}
