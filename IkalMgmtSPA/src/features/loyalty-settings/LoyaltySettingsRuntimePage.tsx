import { useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import type { CurrentScope } from "@shared/scope/current-scope";
import {
  loadLoyaltySettings,
  loyaltyMutations,
  type PointsAdjustment,
  type WalletAdjustment,
} from "./api";
import {
  LoyaltySettingsPage,
  type LoyaltyPageState,
} from "./LoyaltySettingsPage";
import type { LoyaltyRule } from "./model";
import { buildRuleBody } from "./rule-write";
import { buildTierBenefits } from "./tier-benefits";

const value = (data: FormData, name: string) => {
  const entry = data.get(name);
  return typeof entry === "string" ? entry.trim() : "";
};
export function LoyaltySettingsRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [search, setSearch] = useState(""),
    [customerId, setCustomerId] = useState<string | null>(null),
    [generation, setGeneration] = useState(0),
    [submitting, setSubmitting] = useState(false);
  const canReadLoyalty =
    sessionHasPermission(props.session, Permission.LoyaltyAccountRead) ||
    sessionHasPermission(props.session, Permission.LoyaltyManage);
  const canReadWallet =
    sessionHasPermission(props.session, Permission.LoyaltyAccountRead) ||
    sessionHasPermission(props.session, Permission.WalletAdjust);
  const canRead = canReadLoyalty || canReadWallet;
  const canManage = sessionHasPermission(
      props.session,
      Permission.LoyaltyManage,
    ),
    canAdjustPoints =
      canManage ||
      sessionHasPermission(props.session, Permission.LoyaltyPointsAdjust),
    canAdjustWallet = sessionHasPermission(
      props.session,
      Permission.WalletAdjust,
    );
  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope.company?.id,
      props.scope.brand?.id,
      props.scope.salesChannel?.id,
      search,
      customerId,
      generation,
      canRead,
      canReadLoyalty,
      canReadWallet,
    ]),
    (signal) =>
      canRead
        ? loadLoyaltySettings(
            props.locale,
            props.scope,
            search,
            customerId,
            signal,
            { loyalty: canReadLoyalty, wallet: canReadWallet },
          )
        : Promise.reject(new Error("permission-limited")),
  );
  const state: LoyaltyPageState = !canRead
    ? "permission-limited"
    : submitting
      ? "submitting"
      : result.kind;
  const run = async (action: () => Promise<unknown>) => {
    setSubmitting(true);
    try {
      await action();
      setGeneration((v) => v + 1);
    } finally {
      setSubmitting(false);
    }
  };
  const confirm = async (
    title: string,
    consequence: string,
    action: () => Promise<unknown>,
  ) => {
    if (
      await requestConfirmation({
        title,
        consequence,
        scope:
          props.scope.brand?.label ??
          props.scope.company?.label ??
          "Company scope",
        confirmLabel: "Confirm",
      })
    )
      await run(action);
  };
  return (
    <LoyaltySettingsPage
      locale={props.locale}
      state={state}
      {...(result.kind === "success" ? { data: result.value } : {})}
      selectedCustomerId={customerId}
      canManage={canManage}
      canAdjustPoints={canAdjustPoints}
      canAdjustWallet={canAdjustWallet}
      onSearch={(v) => {
        setSearch(v);
        setCustomerId(null);
      }}
      onSelectCustomer={setCustomerId}
      onRetry={() => {
        setGeneration((value) => value + 1);
      }}
      onCreateRule={async (d) =>
        run(() =>
          loyaltyMutations.createRule(
            props.locale,
            buildRuleBody(d, props.scope),
          ),
        )
      }
      onCreateTier={async (d) =>
        run(() =>
          loyaltyMutations.createTier(props.locale, {
            code: value(d, "code"),
            nameEn: value(d, "nameEn"),
            nameAr: value(d, "nameAr"),
            thresholdPoints: Number(value(d, "thresholdPoints")),
            benefits: buildTierBenefits(d),
          }),
        )
      }
      onTransitionRule={async (r: LoyaltyRule) =>
        confirm(
          `${r.status === "ACTIVE" ? "Deactivate" : "Activate"} ${r.code}`,
          "This changes which version is applied to future loyalty activity.",
          () =>
            loyaltyMutations.transitionRule(
              props.locale,
              r.id,
              r.status !== "ACTIVE",
              r.version,
              "Confirmed management transition",
            ),
        )
      }
      onAdjustPoints={async (d) => {
        if (!customerId) return;
        const amount = Number(value(d, "amount"));
        const body: PointsAdjustment = {
          points: amount,
          transactionType: "MANUAL_ADJUSTMENT",
          sourceType: value(d, "sourceType"),
          sourceId: value(d, "sourceId"),
          reason: value(d, "reason"),
          auditReference: value(d, "auditReference"),
          confirmation: "CONFIRM",
        };
        await confirm(
          "Confirm points adjustment",
          `${String(amount)} points will be posted as an immutable ledger entry.`,
          () => loyaltyMutations.adjustPoints(props.locale, customerId, body),
        );
      }}
      onAdjustWallet={async (d) => {
        if (!customerId) return;
        const amount = value(d, "amount");
        const body: WalletAdjustment = {
          amount,
          transactionType: "MANUAL_ADJUSTMENT",
          sourceType: value(d, "sourceType"),
          sourceId: value(d, "sourceId"),
          reason: value(d, "reason"),
          auditReference: value(d, "auditReference"),
          confirmation: "CONFIRM",
        };
        await confirm(
          "Confirm wallet adjustment",
          `${formatCurrencyAmount(
            amount,
            "SAR",
            props.locale,
          )} will be posted as an immutable ledger entry.`,
          () => loyaltyMutations.adjustWallet(props.locale, customerId, body),
        );
      }}
      onRunExpiry={async () =>
        confirm(
          "Run loyalty expiry",
          "All due point lots will be expired with auditable ledger entries.",
          () =>
            loyaltyMutations.runExpiry(props.locale, new Date().toISOString()),
        )
      }
    />
  );
}
export default LoyaltySettingsRuntimePage;
