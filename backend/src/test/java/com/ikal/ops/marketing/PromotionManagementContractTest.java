package com.ikal.ops.marketing;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.marketing.api.PromotionManagementController;
import com.ikal.ops.marketing.dto.PromotionDtos.CampaignResponse;
import com.ikal.ops.marketing.dto.PromotionDtos.CouponResponse;
import com.ikal.ops.marketing.dto.PromotionDtos.SimulationResponse;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class PromotionManagementContractTest {
    @Test
    void exposesDedicatedCampaignCouponSimulationAndRedemptionContracts() {
        assertThat(PromotionManagementController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1");
        route("campaigns", GetMapping.class, "/promotions", "searchPromotionCampaigns");
        route("options", GetMapping.class, "/promotions/options", "getPromotionCampaignOptions");
        route("create", PostMapping.class, "/promotions", "createPromotionCampaign");
        route("detail", GetMapping.class, "/promotions/{id}", "getPromotionCampaign");
        route("update", PatchMapping.class, "/promotions/{id}", "updatePromotionCampaign");
        route("simulate", PostMapping.class, "/promotions/{id}/simulate", "simulatePromotionCampaign");
        route("publish", PostMapping.class, "/promotions/{id}/publish", "publishPromotionCampaign");
        route("deactivate", PostMapping.class, "/promotions/{id}/deactivate", "deactivatePromotionCampaign");
        route("coupons", GetMapping.class, "/coupons", "searchPromotionCoupons");
        route("createCoupon", PostMapping.class, "/coupons", "createPromotionCoupon");
        route("createBatch", PostMapping.class, "/coupons/batches", "createPromotionCouponBatch");
        route("deactivateCoupon", PostMapping.class, "/coupons/{id}/deactivate", "deactivatePromotionCoupon");
        route("redemptions", GetMapping.class, "/coupons/redemptions", "searchPromotionCouponRedemptions");
    }

    @Test
    void projectionsCarryEveryKnowledgeBaseRuleDimension() {
        assertThat(componentNames(CampaignResponse.class)).contains(
                "promotionType", "startsAt", "endsAt", "priority", "combinable", "brandId",
                "salesChannelId", "salesChannelNameEn", "salesChannelNameAr",
                "menuItems",
                "audienceType", "conditions", "effectRules",
                "perCustomerLimit", "totalRedemptionLimit", "status", "version");
        assertThat(componentNames(CouponResponse.class)).contains(
                "code", "startsAt", "endsAt", "totalRedemptionLimit", "perCustomerLimit",
                "redeemedCount", "status");
        assertThat(componentNames(SimulationResponse.class)).contains(
                "eligible", "reasons", "discountAmount", "wouldStack");
    }

    @Test
    void checkoutAndOrderCommitUseTheSameCampaignAndCouponTables() throws Exception {
        String evaluator = Files.readString(Path.of("src/main/java/com/ikal/ops/order/service/JdbcOfferPricingService.java"));
        String snapshot = Files.readString(Path.of("src/main/java/com/ikal/ops/order/service/JdbcOrderOfferSnapshotService.java"));
        assertThat(evaluator).contains("public_offers", "promotion_coupons", "per_customer_limit",
                "total_redemption_limit", "combinable", "priority");
        assertThat(snapshot).contains("order_offer_snapshots", "promotion_coupon_redemptions", "FOR UPDATE");
    }

    @Test
    void legacyCampaignRolesAreMigratedToCanonicalPromotionPermissions() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V241__align_legacy_offer_permissions.sql"));
        assertThat(migration).contains(
                "marketing.campaign.read", "promotion.read",
                "marketing.campaign.manage", "promotion.manage");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents()).map(component -> component.getName()).toArray(String[]::new);
    }

    private static void route(String methodName, Class<? extends java.lang.annotation.Annotation> mapping,
            String path, String operationId) {
        Method method = Arrays.stream(PromotionManagementController.class.getDeclaredMethods())
                .filter(value -> value.getName().equals(methodName)).findFirst().orElseThrow();
        String[] paths = mapping == GetMapping.class ? method.getAnnotation(GetMapping.class).value()
                : mapping == PatchMapping.class ? method.getAnnotation(PatchMapping.class).value()
                : method.getAnnotation(PostMapping.class).value();
        assertThat(paths).containsExactly(path);
        assertThat(method.getAnnotation(io.swagger.v3.oas.annotations.Operation.class).operationId())
                .isEqualTo(operationId);
        assertThat(method.getAnnotation(PreAuthorize.class).value()).contains("promotion.");
    }
}
