import { useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import type { CurrentScope } from "@shared/scope/current-scope";
import {
  requestConfirmation,
  requestTextInput,
} from "@shared/ui/confirmation-flow";
import {
  createCampaign,
  createCoupon,
  createCouponBatch,
  deactivateCampaign,
  deactivateCoupon,
  loadCampaign,
  loadCampaignOptions,
  loadCampaigns,
  loadCoupons,
  loadRedemptions,
  publishCampaign,
  simulateCampaign,
  updateCampaign,
} from "./api";
import { OffersEditorPage, type OffersPageState } from "./OffersEditorPage";
import { campaignFormValues } from "./form-values";
import type { CouponViewModel, SimulationViewModel } from "./model";

const field = (data: FormData, key: string) => {
  const value = data.get(key);
  return typeof value === "string" ? value.trim() : "";
};
const instant = (value: string) => new Date(value).toISOString();

export function OffersEditorRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly mode: "list" | "create" | "detail";
  readonly campaignId: string | null;
}) {
  const navigate = useNavigate();
  const brandId = props.scope.brand?.id ?? null;
  const mayRead =
    sessionHasPermission(props.session, Permission.PromotionRead) ||
    sessionHasPermission(props.session, Permission.PromotionManage);
  const [generation, setGeneration] = useState(0);
  const [mutationState, setMutationState] = useState<OffersPageState | null>(
    null,
  );
  const [simulation, setSimulation] = useState<SimulationViewModel | null>(
    null,
  );
  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.mode,
      props.campaignId,
      generation,
    ]),
    async (signal) => {
      if (brandId === null || !mayRead) return null;
      if (props.mode === "list") {
        return {
          campaigns: await loadCampaigns(props.locale, brandId, signal),
          campaign: null,
          coupons: [],
          redemptions: [],
          options: null,
        };
      }
      if (props.mode === "create") {
        return {
          campaigns: [],
          campaign: null,
          coupons: [],
          redemptions: [],
          options: await loadCampaignOptions(props.locale, brandId, signal),
        };
      }
      if (props.campaignId === null) throw new Error("Campaign id is required");
      const [campaign, coupons, redemptions, options] = await Promise.all([
        loadCampaign(props.locale, props.campaignId, signal),
        loadCoupons(props.locale, props.campaignId, signal),
        loadRedemptions(props.locale, props.campaignId, signal),
        loadCampaignOptions(props.locale, brandId, signal),
      ]);
      return { campaigns: [], campaign, coupons, redemptions, options };
    },
  );
  const loadedState: OffersPageState =
    brandId === null
      ? { kind: "scope-required" }
      : !mayRead
        ? { kind: "permission-limited" }
        : result.kind === "success" && result.value !== null
          ? {
              kind: "success",
              ...result.value,
              canManage: sessionHasPermission(
                props.session,
                Permission.PromotionManage,
              ),
              simulation,
              options: result.value.options ?? null,
            }
          : {
              kind:
                result.kind === "success" || result.kind === "not-found"
                  ? "integration-error"
                  : result.kind,
            };
  const state = mutationState ?? loadedState;
  const mutate = async <T,>(
    action: () => Promise<T>,
    after?: (value: T) => void,
  ) => {
    if (mutationState?.kind === "submitting") return;
    setMutationState({ kind: "submitting" });
    try {
      const response = await action();
      setMutationState(null);
      setGeneration((value) => value + 1);
      after?.(response);
    } catch (error: unknown) {
      const kind = runtimeFailureKind(error);
      setMutationState({
        kind: kind === "not-found" ? "integration-error" : kind,
      });
    }
  };
  const current = loadedState.kind === "success" ? loadedState.campaign : null;

  return (
    <OffersEditorPage
      {...props}
      state={state}
      onRetry={() => {
        setMutationState(null);
        setGeneration((value) => value + 1);
      }}
      onSave={(data) => {
        if (brandId === null) return;
        try {
          const body = campaignFormValues(data, brandId, current?.version);
          if (current === null) {
            void mutate(
              () => createCampaign(props.locale, body),
              (created) => {
                void navigate(`/marketing/offers/${created.id}`);
              },
            );
          } else {
            void mutate(() => updateCampaign(props.locale, current.id, body));
          }
        } catch {
          setMutationState({ kind: "validation" });
        }
      }}
      onSimulate={(data) => {
        if (current === null || brandId === null) return;
        void mutate(
          () =>
            simulateCampaign(props.locale, current.id, {
              brandId,
              salesChannelId: field(data, "salesChannelId"),
              subtotal: field(data, "subtotal"),
              orderType: field(data, "orderType"),
              evaluatedAt: new Date().toISOString(),
              ...(field(data, "customerId")
                ? { customerId: field(data, "customerId") }
                : {}),
              ...(field(data, "couponCode")
                ? { couponCode: field(data, "couponCode") }
                : {}),
            }),
          setSimulation,
        );
      }}
      onPublish={() => {
        if (current === null) return;
        void (async () => {
          const confirmed = await requestConfirmation(
            props.locale === "ar"
              ? `نشر ${current.code} سيجعله مؤهلاً للطلبات المطابقة.`
              : `Publishing ${current.code} makes it eligible for matching orders.`,
          );
          if (confirmed)
            await mutate(() =>
              publishCampaign(props.locale, current.id, current.version),
            );
        })();
      }}
      onDeactivate={() => {
        if (current === null) return;
        void (async () => {
          const reason = await requestTextInput("Deactivation reason");
          if (reason?.trim())
            await mutate(() =>
              deactivateCampaign(props.locale, current.id, reason.trim()),
            );
        })();
      }}
      onCreateCoupon={(data) => {
        if (current === null) return;
        const endsAt = field(data, "endsAt");
        void mutate(() =>
          createCoupon(props.locale, {
            promotionId: current.id,
            code: field(data, "code").toUpperCase(),
            startsAt: instant(field(data, "startsAt")),
            ...(endsAt ? { endsAt: instant(endsAt) } : {}),
            totalRedemptionLimit: Number(field(data, "totalLimit")),
            perCustomerLimit: Number(field(data, "customerLimit")),
          }),
        );
      }}
      onCreateBatch={(data) => {
        if (current === null) return;
        const endsAt = field(data, "endsAt");
        void mutate(() =>
          createCouponBatch(props.locale, {
            promotionId: current.id,
            batchCode: field(data, "batchCode").toUpperCase(),
            prefix: field(data, "prefix").toUpperCase(),
            quantity: Number(field(data, "quantity")),
            startsAt: instant(field(data, "startsAt")),
            ...(endsAt ? { endsAt: instant(endsAt) } : {}),
            totalRedemptionLimit: Number(field(data, "totalLimit")),
            perCustomerLimit: Number(field(data, "customerLimit")),
          }),
        );
      }}
      onDeactivateCoupon={(coupon: CouponViewModel) => {
        void (async () => {
          const reason = await requestTextInput("Coupon deactivation reason");
          if (reason?.trim())
            await mutate(() =>
              deactivateCoupon(props.locale, coupon.id, reason.trim()),
            );
        })();
      }}
    />
  );
}

export default OffersEditorRuntimePage;
