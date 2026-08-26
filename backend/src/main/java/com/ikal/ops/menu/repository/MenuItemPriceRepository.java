package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.MenuItemPrice;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuItemPriceRepository extends JpaRepository<MenuItemPrice, UUID> {

    @Query("select price from MenuItemPrice price where price.id = :id and price.deletedAt is null")
    Optional<MenuItemPrice> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select price from MenuItemPrice price
            where price.menuItemId = :menuItemId and price.deletedAt is null
            order by price.validFrom desc, price.id asc
            """)
    List<MenuItemPrice> findAccessibleByMenuItemId(@Param("menuItemId") UUID menuItemId);

    @Query("""
            select price from MenuItemPrice price
            where price.menuItemId in :menuItemIds and price.deletedAt is null
            order by price.menuItemId asc, price.validFrom desc, price.id asc
            """)
    List<MenuItemPrice> findAccessibleByMenuItemIds(
            @Param("menuItemIds") Collection<UUID> menuItemIds);

    @Query("""
            select price
            from MenuItemPrice price
            where price.menuItemId = :menuItemId
              and price.deletedAt is null
              and price.status = com.ikal.ops.menu.domain.PriceStatus.ACTIVE
              and price.validFrom <= :effectiveDate
              and (price.validTo is null or price.validTo >= :effectiveDate)
              and (price.outletId = :outletId or price.outletId is null)
              and (price.salesChannelId = :salesChannelId or price.salesChannelId is null)
            order by
              case when price.outletId is null then 1 else 0 end,
              case when price.salesChannelId is null then 1 else 0 end,
              price.validFrom desc
            """)
    List<MenuItemPrice> findEffectiveCandidates(
            @Param("menuItemId") UUID menuItemId,
            @Param("outletId") UUID outletId,
            @Param("salesChannelId") UUID salesChannelId,
            @Param("effectiveDate") LocalDate effectiveDate);
}
