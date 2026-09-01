package com.ikal.ops.marketing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.marketing.dto.PromotionDtos.CampaignResponse;
import com.ikal.ops.marketing.dto.PromotionDtos.CampaignWriteRequest;
import com.ikal.ops.marketing.service.PromotionManagementService;
import com.ikal.ops.mgmt.service.PromotionPublishedHook;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PromotionManagementServiceTest {
    @Mock private JdbcTemplate jdbc;
    @Mock private PermissionService permissions;
    @Mock private AuditService audit;
    @Mock private PromotionPublishedHook publishedHook;

    private PromotionManagementService service;
    private UUID companyId;
    private UUID brandId;

    @BeforeEach
    void setUp() {
        service = new PromotionManagementService(
                jdbc, permissions, audit, publishedHook, new ObjectMapper());
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(brandId), eq(companyId)))
                .thenReturn(1);
        when(jdbc.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenReturn(List.of());
    }

    @Test
    void managementPermissionCanReadCampaignsAtCompanyScope() {
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId, "manager",
                Set.of("promotion.manage"), Set.of());
        RequiredScope company = RequiredScope.ikalCompany(companyId);
        when(permissions.hasPermission(user, "promotion.read", company)).thenReturn(false);
        when(permissions.hasPermission(user, "promotion.manage", company)).thenReturn(true);

        assertThat(service.search(brandId, null, null, user)).isEmpty();

        verify(permissions).hasPermission(user, "promotion.read", company);
        verify(permissions).hasPermission(user, "promotion.manage", company);
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).query(sql.capture(), any(RowMapper.class), any(Object[].class));
        assertThat(sql.getValue())
                .contains("CAST(? AS VARCHAR) IS NULL OR o.status = ?")
                .contains("CAST(? AS VARCHAR) IS NULL")
                .contains("concat('%', CAST(? AS VARCHAR), '%')")
                .contains("sales_channel_name_en", "menu_items_json", "promotion_menu_items");
    }

    @Test
    void managementPermissionCanReadCampaignsAtBrandScope() {
        ResolvedScope brand = new ResolvedScope(ScopeType.BRAND, brandId);
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId, "brand-manager",
                Set.of("promotion.manage"), Set.of(brand));
        RequiredScope company = RequiredScope.ikalCompany(companyId);
        when(permissions.hasPermission(user, "promotion.read", company)).thenReturn(false);
        when(permissions.hasPermission(user, "promotion.manage", company)).thenReturn(false);

        assertThat(service.search(brandId, null, null, user)).isEmpty();

        verify(permissions).requireAny(
                user, List.of("promotion.read", "promotion.manage"),
                RequiredScope.brand(brandId));
    }

    @Test
    void campaignOptionsComeFromActiveChannelItemAndAudienceCatalogues() {
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId, "manager",
                Set.of("promotion.manage"), Set.of());
        RequiredScope company = RequiredScope.ikalCompany(companyId);
        when(permissions.hasPermission(user, "promotion.read", company)).thenReturn(false);
        when(permissions.hasPermission(user, "promotion.manage", company)).thenReturn(true);
        when(jdbc.query(anyString(), any(RowMapper.class))).thenReturn(List.of());

        service.options(brandId, user);

        ArgumentCaptor<String> channelSql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).query(channelSql.capture(), any(RowMapper.class));
        assertThat(channelSql.getValue()).contains("FROM sales_channels", "status = 'ACTIVE'");
        ArgumentCaptor<String> scopedSql = ArgumentCaptor.forClass(String.class);
        verify(jdbc, org.mockito.Mockito.times(2))
                .query(scopedSql.capture(), any(RowMapper.class), any(Object[].class));
        assertThat(scopedSql.getAllValues()).anySatisfy(value ->
                assertThat(value).contains("FROM menu_items", "brand_id = ?"));
        assertThat(scopedSql.getAllValues()).anySatisfy(value ->
                assertThat(value).contains("FROM loyalty_tiers", "status = 'ACTIVE'"));
    }

    @Test
    void campaignCreateInsertBindsOneValuePerSqlPlaceholder() {
        org.mockito.Mockito.reset(jdbc);
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(brandId), eq(companyId)))
                .thenReturn(1);
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId, "manager",
                Set.of("promotion.manage"), Set.of());
        RequiredScope company = RequiredScope.ikalCompany(companyId);
        when(permissions.hasPermission(user, "promotion.manage", company)).thenReturn(true);
        Instant startsAt = Instant.parse("2026-08-26T12:00:00Z");
        ObjectMapper mapper = new ObjectMapper();
        CampaignResponse created = new CampaignResponse(
                UUID.randomUUID(), brandId, null, null, null, "WELCOME_10",
                "Welcome", "ترحيب", "Welcome offer", "عرض ترحيبي",
                "ORDER_DISCOUNT", "PERCENTAGE", "10.0000", "0.0000", 10,
                false, true, List.of(), "ALL_CUSTOMERS", null,
                mapper.createObjectNode(), mapper.createObjectNode(), startsAt, null,
                null, null, "DRAFT", null, null, 0L);
        when(jdbc.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenReturn(List.of(created));
        CampaignWriteRequest request = new CampaignWriteRequest(
                brandId, null, "WELCOME_10", "Welcome", "ترحيب",
                "Welcome offer", "عرض ترحيبي", "ORDER_DISCOUNT", "PERCENTAGE",
                new BigDecimal("10.0000"), BigDecimal.ZERO, 10, false, true,
                List.of(), "ALL_CUSTOMERS", null, mapper.createObjectNode(),
                mapper.createObjectNode(), startsAt, null, null, null, null);

        assertThat(service.create(request, user)).isEqualTo(created);

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc, org.mockito.Mockito.times(2)).update(sql.capture(), arguments.capture());
        int insertIndex = sql.getAllValues().get(0).contains("INSERT INTO public_offers") ? 0 : 1;
        long placeholders = sql.getAllValues().get(insertIndex).chars()
                .filter(character -> character == '?').count();
        assertThat(placeholders).isEqualTo(arguments.getAllValues().get(insertIndex).length);
        Object[] insertArguments = arguments.getAllValues().get(insertIndex);
        assertThat(insertArguments[21]).isInstanceOf(java.sql.Timestamp.class);
        assertThat(insertArguments[22]).isNull();
    }

    @Test
    void campaignCreatePersistsEverySelectedMenuItemInOrder() {
        org.mockito.Mockito.reset(jdbc);
        UUID firstItemId = UUID.randomUUID();
        UUID secondItemId = UUID.randomUUID();
        when(jdbc.queryForObject(anyString(), eq(Integer.class), any(Object[].class)))
                .thenReturn(2);
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId, "manager",
                Set.of("promotion.manage"), Set.of());
        when(permissions.hasPermission(user, "promotion.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        Instant startsAt = Instant.parse("2026-08-26T12:00:00Z");
        ObjectMapper mapper = new ObjectMapper();
        CampaignResponse created = new CampaignResponse(
                UUID.randomUUID(), brandId, null, null, null, "MEAL_DEAL",
                "Meal deal", "عرض الوجبة", "Selected items", "العناصر المحددة",
                "ORDER_DISCOUNT", "PERCENTAGE", "10.0000", "0.0000", 10,
                false, true, List.of(), "ALL_CUSTOMERS", null,
                mapper.createObjectNode(), mapper.createObjectNode(), startsAt, null,
                null, null, "DRAFT", null, null, 0L);
        when(jdbc.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenReturn(List.of(created));
        CampaignWriteRequest request = new CampaignWriteRequest(
                brandId, null, "MEAL_DEAL", "Meal deal", "عرض الوجبة",
                "Selected items", "العناصر المحددة", "ORDER_DISCOUNT", "PERCENTAGE",
                new BigDecimal("10.0000"), BigDecimal.ZERO, 10, false, true,
                List.of(firstItemId, secondItemId), "ALL_CUSTOMERS", null,
                mapper.createObjectNode(), mapper.createObjectNode(), startsAt, null,
                null, null, null);

        assertThat(service.create(request, user)).isEqualTo(created);

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc, org.mockito.Mockito.times(4)).update(sql.capture(), arguments.capture());
        List<Object[]> targetInserts = new java.util.ArrayList<>();
        for (int index = 0; index < sql.getAllValues().size(); index++) {
            if (sql.getAllValues().get(index).contains("INSERT INTO promotion_menu_items")) {
                targetInserts.add(arguments.getAllValues().get(index));
            }
        }
        assertThat(targetInserts).hasSize(2);
        Object promotionId = targetInserts.get(0)[0];
        assertThat(promotionId).isInstanceOf(UUID.class);
        assertThat(targetInserts.get(0)).containsExactly(promotionId, firstItemId, 0);
        assertThat(targetInserts.get(1)).containsExactly(promotionId, secondItemId, 1);
    }
}
