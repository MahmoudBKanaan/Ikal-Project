package com.ikal.ops.content.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.dto.PublicOfferResponse;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class PublicOfferService {
    private final JdbcTemplate jdbc;

    public PublicOfferService(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc is required");
    }

    @Transactional(readOnly = true)
    public PageResponse<PublicOfferResponse> list(
            String brandCode, PaginationRequest pagination, String locale) {
        return list(brandCode, pagination, locale, List.of());
    }

    @Transactional(readOnly = true)
    public PageResponse<PublicOfferResponse> list(
            String brandCode,
            PaginationRequest pagination,
            String locale,
            List<UUID> eligibleMenuItemIds) {
        if (!StringUtils.hasText(brandCode) || brandCode.trim().length() > 50) {
            throw new IllegalArgumentException("brandCode is required");
        }
        Objects.requireNonNull(pagination, "pagination is required");
        List<UUID> menuItemIds = eligibleMenuItemIds == null
                ? List.of()
                : eligibleMenuItemIds.stream().filter(Objects::nonNull).distinct().toList();
        if (menuItemIds.size() > 100) {
            throw new IllegalArgumentException("at most 100 menu item ids are allowed");
        }
        UUID brandId = jdbc.query("""
                SELECT id FROM brands
                WHERE lower(brand_code) = lower(?) AND status = 'ACTIVE' AND deleted_at IS NULL
                """, (result, rowNumber) -> result.getObject("id", UUID.class), brandCode.trim())
                .stream().findFirst()
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        String eligibilitySql = menuItemIds.isEmpty()
                ? ""
                : " AND (NOT EXISTS (SELECT 1 FROM promotion_menu_items pmi_all"
                        + " WHERE pmi_all.promotion_id = o.id) OR EXISTS ("
                        + "SELECT 1 FROM promotion_menu_items pmi_match"
                        + " WHERE pmi_match.promotion_id = o.id AND pmi_match.menu_item_id IN ("
                        + String.join(", ", Collections.nCopies(menuItemIds.size(), "?")) + ")))";
        List<Object> filterArguments = new ArrayList<>();
        filterArguments.add(brandId);
        filterArguments.addAll(menuItemIds);
        Long total = jdbc.queryForObject("""
                SELECT count(*) FROM public_offers o
                WHERE o.brand_id = ? AND o.status = 'PUBLISHED' AND o.deleted_at IS NULL
                  AND o.starts_at <= now() AND (o.ends_at IS NULL OR o.ends_at > now())
                """ + eligibilitySql, Long.class, filterArguments.toArray());
        List<Object> listArguments = new ArrayList<>(filterArguments);
        listArguments.add(pagination.size());
        listArguments.add(pagination.offset());
        var offers = jdbc.query("""
                SELECT o.id, o.code, o.title_en, o.title_ar, o.description_en, o.description_ar,
                       o.terms_en, o.terms_ar, o.promotional_price, o.currency, o.menu_item_id,
                       ARRAY(SELECT pmi.menu_item_id FROM promotion_menu_items pmi
                             WHERE pmi.promotion_id = o.id ORDER BY pmi.sort_order) AS menu_item_ids,
                       o.discount_type, o.discount_value, o.minimum_subtotal, o.combinable,
                       o.image_url, o.starts_at, o.ends_at
                FROM public_offers o
                WHERE o.brand_id = ? AND o.status = 'PUBLISHED' AND o.deleted_at IS NULL
                  AND o.starts_at <= now() AND (o.ends_at IS NULL OR o.ends_at > now())
                """ + eligibilitySql + """
                ORDER BY sort_order ASC, starts_at DESC, id ASC
                LIMIT ? OFFSET ?
                """, (result, rowNumber) -> {
                    boolean ar = isArabic(locale);
                    String titleEn = result.getString("title_en");
                    String titleAr = result.getString("title_ar");
                    String descriptionEn = result.getString("description_en");
                    String descriptionAr = result.getString("description_ar");
                    Timestamp endsAt = result.getTimestamp("ends_at");
                    return new PublicOfferResponse(
                            result.getObject("id", UUID.class), result.getString("code"),
                            ar ? titleAr : titleEn, titleEn, titleAr,
                            ar ? descriptionAr : descriptionEn, descriptionEn, descriptionAr,
                            ar ? result.getString("terms_ar") : result.getString("terms_en"),
                            result.getBigDecimal("promotional_price"), result.getString("currency"),
                            result.getObject("menu_item_id", UUID.class),
                            uuidList(result.getArray("menu_item_ids")),
                            result.getString("discount_type"), result.getBigDecimal("discount_value"),
                            result.getBigDecimal("minimum_subtotal"), result.getBoolean("combinable"),
                            result.getString("image_url"),
                            result.getTimestamp("starts_at").toInstant(),
                            endsAt == null ? null : endsAt.toInstant());
                }, listArguments.toArray());
        return PageResponse.of(offers, pagination, total == null ? 0 : total);
    }

    private static boolean isArabic(String locale) {
        return locale != null && locale.toLowerCase(Locale.ROOT).startsWith("ar");
    }

    private static List<UUID> uuidList(java.sql.Array array) throws java.sql.SQLException {
        if (array == null) {
            return List.of();
        }
        Object[] values = (Object[]) array.getArray();
        return java.util.Arrays.stream(values)
                .map(value -> value instanceof UUID uuid ? uuid : UUID.fromString(value.toString()))
                .toList();
    }
}
