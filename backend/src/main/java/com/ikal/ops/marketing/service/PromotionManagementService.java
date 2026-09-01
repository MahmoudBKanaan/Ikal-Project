package com.ikal.ops.marketing.service;

import static com.ikal.ops.marketing.dto.PromotionDtos.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.mgmt.event.PromotionPublished;
import com.ikal.ops.mgmt.service.PromotionPublishedHook;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PromotionManagementService {
    private static final String READ = "promotion.read";
    private static final String MANAGE = "promotion.manage";
    private static final String PUBLISH_CONFIRMATION = "PUBLISH";
    private static final char[] COUPON_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcTemplate jdbc;
    private final PermissionService permissions;
    private final AuditService audit;
    private final PromotionPublishedHook publishedHook;
    private final ObjectMapper json;

    public PromotionManagementService(JdbcTemplate jdbc, PermissionService permissions,
            AuditService audit, PromotionPublishedHook publishedHook, ObjectMapper json) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.permissions = Objects.requireNonNull(permissions);
        this.audit = Objects.requireNonNull(audit);
        this.publishedHook = Objects.requireNonNull(publishedHook);
        this.json = Objects.requireNonNull(json);
    }

    @Transactional(readOnly = true)
    public List<CampaignResponse> search(UUID brandId, String status, String query, CurrentUser user) {
        authorizeRead(user, brandId);
        return jdbc.query("""
                SELECT o.*, sc.name_en AS sales_channel_name_en,
                       sc.name_ar AS sales_channel_name_ar,
                       COALESCE((
                           SELECT jsonb_agg(jsonb_build_object(
                               'value', mi.id::text,
                               'labelEn', mi.display_name_en,
                               'labelAr', mi.display_name_ar)
                               ORDER BY pmi.sort_order)
                           FROM promotion_menu_items pmi
                           JOIN menu_items mi ON mi.id = pmi.menu_item_id
                           WHERE pmi.promotion_id = o.id
                       ), '[]'::jsonb) AS menu_items_json
                FROM public_offers o
                LEFT JOIN sales_channels sc
                  ON sc.id = o.sales_channel_id
                WHERE o.ikal_company_id = ? AND o.brand_id = ? AND o.deleted_at IS NULL
                  AND (CAST(? AS VARCHAR) IS NULL OR o.status = ?)
                  AND (CAST(? AS VARCHAR) IS NULL
                       OR lower(o.code) LIKE lower(concat('%', CAST(? AS VARCHAR), '%'))
                       OR lower(o.title_en) LIKE lower(concat('%', CAST(? AS VARCHAR), '%'))
                       OR lower(o.title_ar) LIKE lower(concat('%', CAST(? AS VARCHAR), '%')))
                ORDER BY o.priority ASC, o.updated_at DESC
                """, this::campaign, user.ikalCompanyId(), brandId,
                blankToNull(status), blankToNull(status), blankToNull(query), blankToNull(query),
                blankToNull(query), blankToNull(query));
    }

    @Transactional(readOnly = true)
    public CampaignOptionsResponse options(UUID brandId, CurrentUser user) {
        authorizeRead(user, brandId);
        List<CampaignOption> salesChannels = jdbc.query("""
                SELECT id::text AS value, name_en AS label_en, name_ar AS label_ar
                FROM sales_channels
                WHERE status = 'ACTIVE' AND deleted_at IS NULL
                ORDER BY name_en, id
                """, this::campaignOption);
        List<CampaignOption> menuItems = jdbc.query("""
                SELECT id::text AS value, display_name_en AS label_en,
                       display_name_ar AS label_ar
                FROM menu_items
                WHERE ikal_company_id = ? AND brand_id = ?
                  AND status = 'ACTIVE' AND deleted_at IS NULL
                ORDER BY display_name_en, id
                """, this::campaignOption, user.ikalCompanyId(), brandId);
        List<CampaignOption> audienceSegments = jdbc.query("""
                SELECT code AS value, name_en AS label_en, name_ar AS label_ar
                FROM loyalty_tiers
                WHERE ikal_company_id = ? AND status = 'ACTIVE'
                ORDER BY threshold_points, code
                """, this::campaignOption, user.ikalCompanyId());
        return new CampaignOptionsResponse(
                List.copyOf(salesChannels), List.copyOf(menuItems),
                List.copyOf(audienceSegments));
    }

    @Transactional(readOnly = true)
    public CampaignResponse get(UUID id, CurrentUser user) {
        CampaignResponse value = campaign(id, user.ikalCompanyId());
        authorizeRead(user, value.brandId());
        return value;
    }

    @Transactional
    public CampaignResponse create(CampaignWriteRequest request, CurrentUser user) {
        validate(request);
        authorize(user, MANAGE, request.brandId());
        List<UUID> menuItemIds = validatedMenuItemIds(
                request.menuItemIds(), user.ikalCompanyId(), request.brandId(), request.discountType());
        UUID compatibilityMenuItemId = menuItemIds.isEmpty() ? null : menuItemIds.getFirst();
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO public_offers (
                    id, ikal_company_id, brand_id, sales_channel_id, code, title_en, title_ar,
                    description_en, description_ar, promotion_type, discount_type, discount_value,
                    minimum_subtotal, priority, combinable, automatic_apply, menu_item_id,
                    audience_type, audience_segment_code, conditions, effect_rules,
                    starts_at, ends_at, per_customer_limit, total_redemption_limit, status)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?::jsonb,?::jsonb,?,?,?,?,'DRAFT')
                """, id, user.ikalCompanyId(), request.brandId(), request.salesChannelId(),
                normalizeCode(request.code()), request.titleEn().trim(), request.titleAr().trim(),
                request.descriptionEn().trim(), request.descriptionAr().trim(), request.promotionType(),
                request.discountType(), MoneyValues.normalize(request.discountValue()),
                MoneyValues.normalize(request.minimumSubtotal()), request.priority(), request.combinable(),
                request.automaticApply(), compatibilityMenuItemId, request.audienceType(),
                normalizedSegment(request), writeJson(request.conditions()), writeJson(request.effectRules()),
                sqlTimestamp(request.startsAt()), sqlTimestamp(request.endsAt()),
                request.perCustomerLimit(), request.totalRedemptionLimit());
        replaceMenuItems(id, menuItemIds);
        record(user, "promotion.campaign.created", id);
        return campaign(id, user.ikalCompanyId());
    }

    @Transactional
    public CampaignResponse update(UUID id, CampaignWriteRequest request, CurrentUser user) {
        validate(request);
        CampaignResponse existing = campaign(id, user.ikalCompanyId());
        authorize(user, MANAGE, existing.brandId());
        if (!existing.brandId().equals(request.brandId())) throw new IllegalArgumentException("brandId is immutable");
        if (request.version() == null || request.version() != existing.version()) {
            throw new jakarta.persistence.OptimisticLockException("Campaign version is stale");
        }
        if (!"DRAFT".equals(existing.status())) throw new IllegalStateException("Only draft campaigns may be edited");
        List<UUID> menuItemIds = validatedMenuItemIds(
                request.menuItemIds(), user.ikalCompanyId(), request.brandId(), request.discountType());
        UUID compatibilityMenuItemId = menuItemIds.isEmpty() ? null : menuItemIds.getFirst();
        jdbc.update("""
                UPDATE public_offers SET sales_channel_id=?, code=?, title_en=?, title_ar=?,
                    description_en=?, description_ar=?, promotion_type=?, discount_type=?, discount_value=?,
                    minimum_subtotal=?, priority=?, combinable=?, automatic_apply=?, menu_item_id=?,
                    audience_type=?, audience_segment_code=?, conditions=?::jsonb, effect_rules=?::jsonb,
                    starts_at=?, ends_at=?, per_customer_limit=?, total_redemption_limit=?,
                    updated_at=now(), version=version+1
                WHERE id=? AND ikal_company_id=? AND version=?
                """, request.salesChannelId(), normalizeCode(request.code()), request.titleEn().trim(),
                request.titleAr().trim(), request.descriptionEn().trim(), request.descriptionAr().trim(),
                request.promotionType(), request.discountType(), MoneyValues.normalize(request.discountValue()),
                MoneyValues.normalize(request.minimumSubtotal()), request.priority(), request.combinable(),
                request.automaticApply(), compatibilityMenuItemId, request.audienceType(), normalizedSegment(request),
                writeJson(request.conditions()), writeJson(request.effectRules()),
                sqlTimestamp(request.startsAt()), sqlTimestamp(request.endsAt()),
                request.perCustomerLimit(), request.totalRedemptionLimit(), id, user.ikalCompanyId(), request.version());
        replaceMenuItems(id, menuItemIds);
        record(user, "promotion.campaign.updated", id);
        return campaign(id, user.ikalCompanyId());
    }

    @Transactional(readOnly = true)
    public SimulationResponse simulate(UUID id, SimulationRequest request, CurrentUser user) {
        CampaignResponse campaign = campaign(id, user.ikalCompanyId());
        authorize(user, MANAGE, campaign.brandId());
        List<String> reasons = new ArrayList<>();
        if (!campaign.brandId().equals(request.brandId())) reasons.add("BRAND_NOT_ELIGIBLE");
        if (campaign.salesChannelId() != null && !campaign.salesChannelId().equals(request.salesChannelId()))
            reasons.add("CHANNEL_NOT_ELIGIBLE");
        if (request.evaluatedAt().isBefore(campaign.startsAt())) reasons.add("NOT_STARTED");
        if (campaign.endsAt() != null && !request.evaluatedAt().isBefore(campaign.endsAt())) reasons.add("EXPIRED");
        if (request.subtotal().compareTo(new BigDecimal(campaign.minimumSubtotal())) < 0)
            reasons.add("MINIMUM_SUBTOTAL_NOT_MET");
        if (("AUTHENTICATED".equals(campaign.audienceType()) || "NEW_CUSTOMERS".equals(campaign.audienceType()))
                && request.customerId() == null) reasons.add("AUDIENCE_NOT_ELIGIBLE");
        if ("SEGMENT".equals(campaign.audienceType())) reasons.add("SEGMENT_REQUIRES_SERVER_MEMBERSHIP");
        String requiredOrderType = campaign.conditions().path("orderType").asText(null);
        if (requiredOrderType != null && !requiredOrderType.equals(request.orderType()))
            reasons.add("ORDER_TYPE_NOT_ELIGIBLE");
        if (request.couponCode() != null && !couponEligible(id, request, user.ikalCompanyId()))
            reasons.add("COUPON_NOT_ELIGIBLE");
        BigDecimal discount = reasons.isEmpty() ? discount(campaign, request.subtotal()) : BigDecimal.ZERO;
        return new SimulationResponse(id, reasons.isEmpty(), List.copyOf(reasons),
                MoneyValues.normalize(discount).toPlainString(), campaign.combinable(),
                reasons.isEmpty() ? "ELIGIBLE" : "INELIGIBLE");
    }

    @Transactional
    public CampaignResponse publish(UUID id, PublicationRequest request, CurrentUser user) {
        CampaignResponse campaign = campaign(id, user.ikalCompanyId());
        authorize(user, MANAGE, campaign.brandId());
        if (!PUBLISH_CONFIRMATION.equals(request.confirmation()))
            throw new IllegalArgumentException("confirmation must equal PUBLISH");
        if (request.version() != campaign.version()) throw new jakarta.persistence.OptimisticLockException("Campaign version is stale");
        if (!"DRAFT".equals(campaign.status())) throw new IllegalStateException("Only draft campaigns may be published");
        if (campaign.endsAt() != null && !campaign.endsAt().isAfter(Instant.now()))
            throw new IllegalStateException("Expired campaign cannot be published");
        jdbc.update("""
                UPDATE public_offers SET status='PUBLISHED', published_at=now(), published_by=?,
                    updated_at=now(), version=version+1 WHERE id=? AND version=?
                """, user.userId(), id, request.version());
        record(user, "promotion.campaign.published", id);
        publishedHook.onPublished(new PromotionPublished(user.ikalCompanyId(), id, campaign.brandId(),
                campaign.titleEn(), campaign.titleAr(), user.userId()));
        return campaign(id, user.ikalCompanyId());
    }

    @Transactional
    public CampaignResponse deactivate(UUID id, DeactivationRequest request, CurrentUser user) {
        CampaignResponse campaign = campaign(id, user.ikalCompanyId());
        authorize(user, MANAGE, campaign.brandId());
        jdbc.update("""
                UPDATE public_offers SET status='ARCHIVED', deactivated_at=now(), deactivated_by=?,
                    deactivation_reason=?,
                    updated_at=now(), version=version+1 WHERE id=?
                """, user.userId(), request.reason().trim(), id);
        record(user, "promotion.campaign.deactivated", id);
        return campaign(id, user.ikalCompanyId());
    }

    @Transactional(readOnly = true)
    public List<CouponResponse> coupons(UUID promotionId, String status, CurrentUser user) {
        CampaignResponse campaign = campaign(promotionId, user.ikalCompanyId());
        authorizeRead(user, campaign.brandId());
        return jdbc.query("""
                SELECT c.*, (SELECT count(*) FROM promotion_coupon_redemptions r
                    WHERE r.coupon_id=c.id AND r.status='REDEEMED') redeemed_count
                FROM promotion_coupons c WHERE c.ikal_company_id=? AND c.promotion_id=?
                  AND (CAST(? AS VARCHAR) IS NULL OR c.status=?) ORDER BY c.created_at DESC
                """, this::coupon, user.ikalCompanyId(), promotionId, blankToNull(status), blankToNull(status));
    }

    @Transactional
    public CouponResponse createCoupon(CouponCreateRequest request, CurrentUser user) {
        CampaignResponse campaign = campaign(request.promotionId(), user.ikalCompanyId());
        authorize(user, MANAGE, campaign.brandId());
        validateDates(request.startsAt(), request.endsAt());
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO promotion_coupons (id,ikal_company_id,promotion_id,code,starts_at,ends_at,
                    total_redemption_limit,per_customer_limit,created_by)
                VALUES (?,?,?,?,?,?,?,?,?)
                """, id, user.ikalCompanyId(), request.promotionId(), normalizeCode(request.code()),
                sqlTimestamp(request.startsAt()), sqlTimestamp(request.endsAt()), request.totalRedemptionLimit(),
                request.perCustomerLimit(), user.userId());
        record(user, "promotion.coupon.created", id);
        return coupon(id, user.ikalCompanyId());
    }

    @Transactional
    public CouponBatchResponse createBatch(CouponBatchRequest request, CurrentUser user) {
        CampaignResponse campaign = campaign(request.promotionId(), user.ikalCompanyId());
        authorize(user, MANAGE, campaign.brandId());
        validateDates(request.startsAt(), request.endsAt());
        UUID batchId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO promotion_coupon_batches (id,ikal_company_id,promotion_id,batch_code,quantity,
                    prefix,starts_at,ends_at,per_coupon_limit,total_redemption_limit,
                    per_customer_limit,created_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)
                """, batchId, user.ikalCompanyId(), request.promotionId(), normalizeCode(request.batchCode()),
                request.quantity(), blankToNull(request.prefix()),
                sqlTimestamp(request.startsAt()), sqlTimestamp(request.endsAt()),
                request.totalRedemptionLimit(), request.totalRedemptionLimit(),
                request.perCustomerLimit(), user.userId());
        List<CouponResponse> created = new ArrayList<>();
        for (int i = 0; i < request.quantity(); i++) {
            UUID id = UUID.randomUUID();
            String code = (blankToNull(request.prefix()) == null ? "" : normalizeCode(request.prefix()) + "-") + randomCode(10);
            jdbc.update("""
                    INSERT INTO promotion_coupons (id,ikal_company_id,promotion_id,batch_id,code,starts_at,ends_at,
                        total_redemption_limit,per_customer_limit,created_by) VALUES (?,?,?,?,?,?,?,?,?,?)
                    """, id, user.ikalCompanyId(), request.promotionId(), batchId, code,
                    sqlTimestamp(request.startsAt()), sqlTimestamp(request.endsAt()),
                    request.totalRedemptionLimit(), request.perCustomerLimit(), user.userId());
            created.add(coupon(id, user.ikalCompanyId()));
        }
        record(user, "promotion.coupon.batch.created", batchId);
        return new CouponBatchResponse(batchId, normalizeCode(request.batchCode()), List.copyOf(created));
    }

    @Transactional
    public CouponResponse deactivateCoupon(UUID id, DeactivationRequest request, CurrentUser user) {
        CouponResponse coupon = coupon(id, user.ikalCompanyId());
        CampaignResponse campaign = campaign(coupon.promotionId(), user.ikalCompanyId());
        authorize(user, MANAGE, campaign.brandId());
        jdbc.update("""
                UPDATE promotion_coupons SET status='INACTIVE',deactivated_at=now(),deactivated_by=?,
                    deactivation_reason=?,
                    updated_at=now(),version=version+1 WHERE id=?
                """, user.userId(), request.reason().trim(), id);
        record(user, "promotion.coupon.deactivated", id);
        return coupon(id, user.ikalCompanyId());
    }

    @Transactional(readOnly = true)
    public List<RedemptionResponse> redemptions(UUID promotionId, UUID couponId, UUID customerId,
            Instant from, Instant to, CurrentUser user) {
        if (promotionId != null) {
            authorizeRead(user, campaign(promotionId, user.ikalCompanyId()).brandId());
        } else {
            permissions.requireAny(user, List.of(READ, MANAGE),
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
        }
        return jdbc.query("""
                SELECT r.*, c.code coupon_code FROM promotion_coupon_redemptions r
                JOIN promotion_coupons c ON c.id=r.coupon_id
                WHERE r.ikal_company_id=? AND (CAST(? AS UUID) IS NULL OR r.promotion_id=?)
                  AND (CAST(? AS UUID) IS NULL OR r.coupon_id=?)
                  AND (CAST(? AS UUID) IS NULL OR r.customer_id=?)
                  AND (CAST(? AS TIMESTAMPTZ) IS NULL OR r.redeemed_at>=?)
                  AND (CAST(? AS TIMESTAMPTZ) IS NULL OR r.redeemed_at<?)
                ORDER BY r.redeemed_at DESC LIMIT 500
                """, (rs, row) -> new RedemptionResponse(rs.getObject("id", UUID.class),
                        rs.getObject("coupon_id", UUID.class), rs.getString("coupon_code"),
                        rs.getObject("promotion_id", UUID.class), rs.getObject("customer_id", UUID.class),
                        rs.getObject("order_id", UUID.class), rs.getBigDecimal("discount_amount").toPlainString(),
                        rs.getString("status"), rs.getObject("redeemed_at", java.time.OffsetDateTime.class).toInstant()),
                user.ikalCompanyId(), promotionId, promotionId, couponId, couponId, customerId, customerId,
                sqlTimestamp(from), sqlTimestamp(from), sqlTimestamp(to), sqlTimestamp(to));
    }

    private CampaignResponse campaign(UUID id, UUID companyId) {
        return jdbc.query("""
                SELECT o.*, sc.name_en AS sales_channel_name_en,
                       sc.name_ar AS sales_channel_name_ar,
                       COALESCE((
                           SELECT jsonb_agg(jsonb_build_object(
                               'value', mi.id::text,
                               'labelEn', mi.display_name_en,
                               'labelAr', mi.display_name_ar)
                               ORDER BY pmi.sort_order)
                           FROM promotion_menu_items pmi
                           JOIN menu_items mi ON mi.id = pmi.menu_item_id
                           WHERE pmi.promotion_id = o.id
                       ), '[]'::jsonb) AS menu_items_json
                FROM public_offers o
                LEFT JOIN sales_channels sc
                  ON sc.id = o.sales_channel_id
                WHERE o.id=? AND o.ikal_company_id=? AND o.deleted_at IS NULL
                """,
                this::campaign, id, companyId).stream().findFirst()
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("promotion"));
    }

    private CampaignResponse campaign(ResultSet rs, int row) throws SQLException {
        return new CampaignResponse(rs.getObject("id", UUID.class), rs.getObject("brand_id", UUID.class),
                rs.getObject("sales_channel_id", UUID.class), rs.getString("sales_channel_name_en"),
                rs.getString("sales_channel_name_ar"), rs.getString("code"), rs.getString("title_en"),
                rs.getString("title_ar"), rs.getString("description_en"), rs.getString("description_ar"),
                rs.getString("promotion_type"), rs.getString("discount_type"), decimal(rs, "discount_value"),
                decimal(rs, "minimum_subtotal"), rs.getInt("priority"), rs.getBoolean("combinable"),
                rs.getBoolean("automatic_apply"), readCampaignOptions(rs.getString("menu_items_json")),
                rs.getString("audience_type"), rs.getString("audience_segment_code"),
                readJson(rs.getString("conditions")), readJson(rs.getString("effect_rules")),
                instant(rs, "starts_at"), instant(rs, "ends_at"), (Integer) rs.getObject("per_customer_limit"),
                (Integer) rs.getObject("total_redemption_limit"), rs.getString("status"),
                instant(rs, "published_at"), instant(rs, "deactivated_at"), rs.getLong("version"));
    }

    private CampaignOption campaignOption(ResultSet rs, int row) throws SQLException {
        return new CampaignOption(
                rs.getString("value"), rs.getString("label_en"), rs.getString("label_ar"));
    }

    private List<CampaignOption> readCampaignOptions(String value) {
        JsonNode items = readJson(value);
        if (!items.isArray()) throw new IllegalStateException("Stored campaign menu items are invalid");
        List<CampaignOption> result = new ArrayList<>();
        for (JsonNode item : items) {
            result.add(new CampaignOption(
                    item.path("value").asText(), item.path("labelEn").asText(),
                    item.path("labelAr").asText()));
        }
        return List.copyOf(result);
    }

    private List<UUID> validatedMenuItemIds(
            List<UUID> requested, UUID companyId, UUID brandId, String discountType) {
        List<UUID> values = requested == null ? List.of() : List.copyOf(requested);
        if (values.size() > 500) throw new IllegalArgumentException("menuItemIds cannot exceed 500 items");
        if (values.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("menuItemIds cannot contain null");
        }
        List<UUID> distinct = List.copyOf(new LinkedHashSet<>(values));
        if (distinct.size() != values.size()) {
            throw new IllegalArgumentException("menuItemIds cannot contain duplicates");
        }
        if ("FIXED_ITEM_PRICE".equals(discountType) && distinct.isEmpty()) {
            throw new IllegalArgumentException("menuItemIds is required for fixed item price");
        }
        if (distinct.isEmpty()) return distinct;

        String placeholders = String.join(",", java.util.Collections.nCopies(distinct.size(), "?"));
        List<Object> arguments = new ArrayList<>();
        arguments.add(companyId);
        arguments.add(brandId);
        arguments.addAll(distinct);
        Integer matched = jdbc.queryForObject("""
                SELECT count(*) FROM menu_items
                WHERE ikal_company_id=? AND brand_id=? AND status='ACTIVE' AND deleted_at IS NULL
                  AND id IN (%s)
                """.formatted(placeholders), Integer.class, arguments.toArray());
        if (matched == null || matched != distinct.size()) {
            throw new IllegalArgumentException("Every menu item must be active and belong to the campaign brand");
        }
        return distinct;
    }

    private void replaceMenuItems(UUID promotionId, List<UUID> menuItemIds) {
        jdbc.update("DELETE FROM promotion_menu_items WHERE promotion_id=?", promotionId);
        for (int index = 0; index < menuItemIds.size(); index++) {
            jdbc.update("""
                    INSERT INTO promotion_menu_items (promotion_id, menu_item_id, sort_order)
                    VALUES (?, ?, ?)
                    """, promotionId, menuItemIds.get(index), index);
        }
    }

    private CouponResponse coupon(UUID id, UUID companyId) {
        return jdbc.query("""
                SELECT c.*, (SELECT count(*) FROM promotion_coupon_redemptions r
                    WHERE r.coupon_id=c.id AND r.status='REDEEMED') redeemed_count
                FROM promotion_coupons c WHERE c.id=? AND c.ikal_company_id=?
                """, this::coupon, id, companyId).stream().findFirst()
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("coupon"));
    }

    private CouponResponse coupon(ResultSet rs, int row) throws SQLException {
        return new CouponResponse(rs.getObject("id", UUID.class), rs.getObject("promotion_id", UUID.class),
                rs.getObject("batch_id", UUID.class), rs.getString("code"), instant(rs, "starts_at"),
                instant(rs, "ends_at"), rs.getInt("total_redemption_limit"), rs.getInt("per_customer_limit"),
                rs.getLong("redeemed_count"), rs.getString("status"), rs.getLong("version"));
    }

    private void authorize(CurrentUser user, String permission, UUID brandId) {
        requireBrand(user, brandId);
        if (permissions.hasPermission(user, permission,
                RequiredScope.ikalCompany(user.ikalCompanyId()))) return;
        permissions.require(user, permission, RequiredScope.brand(brandId));
    }

    private void authorizeRead(CurrentUser user, UUID brandId) {
        requireBrand(user, brandId);
        RequiredScope company = RequiredScope.ikalCompany(user.ikalCompanyId());
        if (permissions.hasPermission(user, READ, company)
                || permissions.hasPermission(user, MANAGE, company)) return;
        permissions.requireAny(user, List.of(READ, MANAGE), RequiredScope.brand(brandId));
    }

    private void requireBrand(CurrentUser user, UUID brandId) {
        Integer exists = jdbc.queryForObject("SELECT count(*) FROM brands WHERE id=? AND ikal_company_id=? AND deleted_at IS NULL",
                Integer.class, brandId, user.ikalCompanyId());
        if (exists == null || exists == 0) throw NotFoundOrAccessDeniedException.forResource("brand");
    }

    private boolean couponEligible(UUID campaignId, SimulationRequest request, UUID companyId) {
        String code = normalizeCode(request.couponCode());
        Integer count = jdbc.queryForObject("""
                SELECT count(*) FROM promotion_coupons c
                WHERE c.ikal_company_id=? AND c.promotion_id=? AND upper(c.code)=? AND c.status='ACTIVE'
                  AND c.starts_at<=? AND (c.ends_at IS NULL OR c.ends_at>?)
                  AND (SELECT count(*) FROM promotion_coupon_redemptions r
                       WHERE r.coupon_id=c.id AND r.status='REDEEMED') < c.total_redemption_limit
                  AND (? IS NULL OR (SELECT count(*) FROM promotion_coupon_redemptions r
                       WHERE r.coupon_id=c.id AND r.customer_id=? AND r.status='REDEEMED') < c.per_customer_limit)
                """, Integer.class, companyId, campaignId, code,
                sqlTimestamp(request.evaluatedAt()), sqlTimestamp(request.evaluatedAt()),
                request.customerId(), request.customerId());
        return count != null && count > 0;
    }

    private static BigDecimal discount(CampaignResponse campaign, BigDecimal subtotal) {
        BigDecimal value = new BigDecimal(campaign.discountValue());
        BigDecimal calculated = switch (campaign.discountType()) {
            case "PERCENTAGE" -> subtotal.multiply(value).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP).min(subtotal);
            case "FIXED_AMOUNT" -> value.min(subtotal);
            case "FIXED_ITEM_PRICE" -> BigDecimal.ZERO;
            default -> throw new IllegalStateException("Unsupported campaign effect");
        };
        JsonNode cap = campaign.effectRules().path("maximumDiscount");
        return cap.isMissingNode() ? calculated : calculated.min(new BigDecimal(cap.asText()));
    }

    private static void validate(CampaignWriteRequest request) {
        validateDates(request.startsAt(), request.endsAt());
        if (request.discountValue().signum() <= 0) throw new IllegalArgumentException("discountValue must be positive");
        if ("PERCENTAGE".equals(request.discountType()) && request.discountValue().compareTo(new BigDecimal("100")) > 0)
            throw new IllegalArgumentException("percentage discount cannot exceed 100");
        if ("SEGMENT".equals(request.audienceType()) && blankToNull(request.audienceSegmentCode()) == null)
            throw new IllegalArgumentException("audienceSegmentCode is required for segment audience");
        if (!request.conditions().isObject() || !request.effectRules().isObject())
            throw new IllegalArgumentException("conditions and effectRules must be JSON objects");
        JsonNode orderType = request.conditions().path("orderType");
        if (!orderType.isMissingNode() && !List.of("DELIVERY", "PICKUP", "DINE_IN").contains(orderType.asText()))
            throw new IllegalArgumentException("conditions.orderType is invalid");
        JsonNode cap = request.effectRules().path("maximumDiscount");
        if (!cap.isMissingNode()) {
            try {
                if (new BigDecimal(cap.asText()).signum() <= 0)
                    throw new IllegalArgumentException("effectRules.maximumDiscount must be positive");
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("effectRules.maximumDiscount must be a decimal string", exception);
            }
        }
    }

    private static void validateDates(Instant start, Instant end) {
        if (end != null && !end.isAfter(start)) throw new IllegalArgumentException("endsAt must be after startsAt");
    }
    private static String normalizedSegment(CampaignWriteRequest request) {
        return "SEGMENT".equals(request.audienceType()) ? request.audienceSegmentCode().trim() : null;
    }
    private static String normalizeCode(String value) { return value.trim().toUpperCase(Locale.ROOT); }
    private static String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static String randomCode(int length) { StringBuilder value = new StringBuilder(length); for (int i=0;i<length;i++) value.append(COUPON_ALPHABET[RANDOM.nextInt(COUPON_ALPHABET.length)]); return value.toString(); }
    private static String decimal(ResultSet rs, String column) throws SQLException { BigDecimal value=rs.getBigDecimal(column); return value == null ? null : value.toPlainString(); }
    private static java.sql.Timestamp sqlTimestamp(Instant value) { return value == null ? null : java.sql.Timestamp.from(value); }
    private static Instant instant(ResultSet rs, String column) throws SQLException { java.time.OffsetDateTime value=rs.getObject(column, java.time.OffsetDateTime.class); return value == null ? null : value.toInstant(); }
    private String writeJson(JsonNode value) { try { return json.writeValueAsString(value); } catch (JsonProcessingException e) { throw new IllegalArgumentException("Invalid rule JSON", e); } }
    private JsonNode readJson(String value) { try { return json.readTree(value); } catch (JsonProcessingException e) { throw new IllegalStateException("Stored rule JSON is invalid", e); } }
    private void record(CurrentUser user, String action, UUID id) { audit.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(), action, "PROMOTION", id)); }
}
