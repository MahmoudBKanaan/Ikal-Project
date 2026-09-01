import {
  requestConfirmation,
  requestTextInput,
} from "@shared/ui/confirmation-flow";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import {
  createPrice,
  deactivatePrice,
  loadEffectivePrice,
  loadPriceContext,
  loadPriceHistory,
  loadPrice,
  updatePrice,
} from "./api";
import { PriceEditorPage } from "./PriceEditorPage";
import type { PriceEditorRowViewModel, PriceEditorState } from "./model";
import { useState } from "react";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

export function PriceEditorRuntimePage(props: {
  readonly itemId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [mutationGeneration, setMutationGeneration] = useState(0);
  const [mutationState, setMutationState] = useState<PriceEditorState | null>(
    null,
  );
  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.itemId,
      mutationGeneration,
    ]),
    async (signal) => {
      const [prices, context] = await Promise.all([
        loadPriceHistory(props.locale, props.itemId, signal),
        loadPriceContext(props.locale, props.itemId, signal),
      ]);
      const effectivePrice = await loadEffectivePrice(
        props.locale,
        props.itemId,
        context.businessDate,
        props.scope.outlet?.id,
        props.scope.salesChannel?.id,
      ).catch(() => null);
      return { prices, context, effectivePrice };
    },
  );
  const loadedState: PriceEditorState =
    result.kind === "success"
      ? {
          kind: "success",
          prices: result.value.prices,
          effectivePrice: result.value.effectivePrice,
          currency: result.value.context.currency,
          businessDate: result.value.context.businessDate,
          outlets: result.value.context.outlets,
          salesChannels: result.value.context.salesChannels,
          canManage: sessionHasPermission(
            props.session,
            Permission.MenuPriceManage,
          ),
        }
      : {
          kind: result.kind === "not-found" ? "integration-error" : result.kind,
        };
  const state = mutationState ?? loadedState;
  const mutate = async (action: () => Promise<unknown>) => {
    if (mutationState?.kind === "submitting") return;
    setMutationState({ kind: "submitting" });
    try {
      await action();
      setMutationState(null);
      setMutationGeneration((value) => value + 1);
    } catch (error: unknown) {
      const kind = runtimeFailureKind(error);
      setMutationState({
        kind: kind === "not-found" ? "integration-error" : kind,
      });
    }
  };
  const optionalValue = (value: string | undefined) =>
    value === undefined || value === "" ? null : value;
  const body = (values: Readonly<Record<string, string>>) => {
    const validTo = optionalValue(values["validTo"]);
    return {
      price: values["price"] ?? "",
      currency:
        values["currency"] ??
        (loadedState.kind === "success" ? loadedState.currency : ""),
      taxIncluded: values["taxIncluded"] === "true",
      validFrom: values["validFrom"] ?? "",
      ...(validTo === null ? {} : { validTo }),
    };
  };
  const edit = async (
    price: PriceEditorRowViewModel,
    values: Readonly<Record<string, string>>,
  ) => {
    const latest = await loadPrice(props.locale, price.id);
    await mutate(() =>
      updatePrice(props.locale, latest.id, {
        ...body(values),
        version: latest.version,
      }),
    );
  };
  return (
    <PriceEditorPage
      {...props}
      state={state}
      confirmPriceChange={async (summary) =>
        await requestConfirmation(
          `${formatCurrencyAmount(
            summary.exactAmount,
            summary.currency,
            props.locale,
          )}\n${summary.validFrom}`,
        )
      }
      onCreatePrice={(values) => {
        const context = {
          outletId: optionalValue(values["outletId"]),
          salesChannelId: optionalValue(values["salesChannelId"]),
        };
        void mutate(() =>
          createPrice(props.locale, props.itemId, {
            ...body(values),
            ...(context.outletId === null
              ? {}
              : { outletId: context.outletId }),
            ...(context.salesChannelId === null
              ? {}
              : { salesChannelId: context.salesChannelId }),
          }),
        );
      }}
      onUpdatePrice={(price, values) => {
        void edit(price, values);
      }}
      onDeactivatePrice={(price) => {
        void (async () => {
          const reason = await requestTextInput("Deactivation reason");
          if (reason?.trim())
            await mutate(() =>
              deactivatePrice(
                props.locale,
                price.id,
                price.version,
                reason.trim(),
              ),
            );
        })();
      }}
    />
  );
}

export default PriceEditorRuntimePage;
