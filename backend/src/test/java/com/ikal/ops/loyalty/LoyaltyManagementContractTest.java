package com.ikal.ops.loyalty;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.loyalty.api.LoyaltyManagementController;
import com.ikal.ops.loyalty.dto.LoyaltyDtos.LoyaltyAccountResponse;
import com.ikal.ops.loyalty.dto.LoyaltyDtos.PointsAdjustmentRequest;
import com.ikal.ops.loyalty.dto.LoyaltyDtos.RuleResponse;
import com.ikal.ops.loyalty.dto.LoyaltyDtos.WalletAdjustmentRequest;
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
class LoyaltyManagementContractTest {
    @Test
    void exposesDedicatedRuleTierLedgerAdjustmentAndReconciliationOperations() {
        assertThat(LoyaltyManagementController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1");
        route("rules", GetMapping.class, "/loyalty/rules", "searchLoyaltyRules");
        route("createRule", PostMapping.class, "/loyalty/rules", "createLoyaltyRule");
        route("rule", GetMapping.class, "/loyalty/rules/{id}", "getLoyaltyRule");
        route("updateRule", PatchMapping.class, "/loyalty/rules/{id}", "updateLoyaltyRule");
        route("activateRule", PostMapping.class, "/loyalty/rules/{id}/activate", "activateLoyaltyRule");
        route("deactivateRule", PostMapping.class, "/loyalty/rules/{id}/deactivate", "deactivateLoyaltyRule");
        route("tiers", GetMapping.class, "/loyalty/tiers", "listLoyaltyTiers");
        route("customers", GetMapping.class, "/loyalty/customers", "searchLoyaltyCustomers");
        route("createTier", PostMapping.class, "/loyalty/tiers", "createLoyaltyTier");
        route("updateTier", PatchMapping.class, "/loyalty/tiers/{id}", "updateLoyaltyTier");
        route("loyaltyAccount", GetMapping.class, "/loyalty/accounts/{customerId}", "getManagementLoyaltyAccount");
        route("adjustPoints", PostMapping.class, "/loyalty/accounts/{customerId}/adjustments", "adjustLoyaltyPoints");
        route("earn", PostMapping.class, "/loyalty/accounts/{customerId}/earn", "recordLoyaltyEarning");
        route("redeem", PostMapping.class, "/loyalty/accounts/{customerId}/redeem", "recordLoyaltyRedemption");
        route("refundPoints", PostMapping.class, "/loyalty/accounts/{customerId}/refund", "recordLoyaltyRefund");
        route("expire", PostMapping.class, "/loyalty/expiry/run", "runLoyaltyExpiry");
        route("walletAccount", GetMapping.class, "/wallet/accounts/{customerId}", "getManagementWalletAccount");
        route("adjustWallet", PostMapping.class, "/wallet/accounts/{customerId}/adjustments", "adjustWalletBalance");
        route("refundWallet", PostMapping.class, "/wallet/accounts/{customerId}/refund", "recordWalletRefund");
        route("reconcile", GetMapping.class, "/loyalty/reconciliation/{customerId}", "reconcileLoyaltyWallet");
    }

    @Test
    void contractsCarryRuleVersioningAndControlledAdjustmentEvidence() {
        assertThat(components(RuleResponse.class)).contains(
                "ruleVersion", "ruleType", "pointsPerSar", "sarPerPoint", "minimumPoints",
                "expiryDays", "scopeType", "scopeId", "validFrom", "validTo", "status", "version");
        assertThat(components(PointsAdjustmentRequest.class)).contains(
                "points", "transactionType", "sourceType", "sourceId", "reason",
                "auditReference", "confirmation");
        assertThat(components(WalletAdjustmentRequest.class)).contains(
                "amount", "transactionType", "sourceType", "sourceId", "reason",
                "auditReference", "confirmation");
        assertThat(components(LoyaltyAccountResponse.class)).contains(
                "pointsBalance", "lifetimePointsEarned", "lifetimePointsRedeemed",
                "tier", "nextTierPoints", "reconciled", "ledger");
    }

    @Test
    void ledgersAreAppendOnlyAndBalancesAreDerived() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V216__activate_loyalty_and_wallet_ledgers.sql"));
        String service = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/loyalty/service/LoyaltyManagementService.java"));
        assertThat(migration).contains(
                "CREATE VIEW loyalty_account_balances",
                "CREATE VIEW wallet_account_balances",
                "protect_loyalty_wallet_ledger",
                "loyalty_point_allocations");
        assertThat(service).contains(
                "EARN", "REDEEM", "EXPIRE", "REFUND",
                "synchronizeLoyaltySummary",
                "Insufficient loyalty points", "Insufficient wallet balance");
    }

    @Test
    void nullableSearchParametersHaveExplicitPostgresTypes() throws Exception {
        String service = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/loyalty/service/LoyaltyManagementService.java"));
        assertThat(service).contains(
                "CAST(? AS VARCHAR) IS NULL OR status=CAST(? AS VARCHAR)",
                "CAST(? AS VARCHAR) IS NULL OR rule_type=CAST(? AS VARCHAR)",
                "ikal_normalize_arabic_search(CAST(? AS VARCHAR))");
    }

    private static String[] components(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static void route(String methodName,
            Class<? extends java.lang.annotation.Annotation> mapping,
            String path, String operationId) {
        Method method = Arrays.stream(LoyaltyManagementController.class.getDeclaredMethods())
                .filter(value -> value.getName().equals(methodName)).findFirst().orElseThrow();
        String[] paths = mapping == GetMapping.class
                ? method.getAnnotation(GetMapping.class).value()
                : mapping == PatchMapping.class
                    ? method.getAnnotation(PatchMapping.class).value()
                    : method.getAnnotation(PostMapping.class).value();
        assertThat(paths).containsExactly(path);
        assertThat(method.getAnnotation(
                io.swagger.v3.oas.annotations.Operation.class).operationId())
                .isEqualTo(operationId);
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .containsAnyOf("loyalty.", "wallet.");
    }
}
