import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  createPrice,
  deactivatePrice,
  loadEffectivePrice,
  loadPrice,
  loadPrices,
  updatePrice,
} from "./api";
import { PriceEditorPage } from "./PriceEditorPage";
import type { PriceEditorRowViewModel, PriceEditorState } from "./model";
import { useState } from "react";
import { runtimeFailureKind } from "@shared/api/runtime-failure";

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
      const prices = await loadPrices(props.locale, props.itemId, signal);
      const effectivePrice = await loadEffectivePrice(
        props.locale,
        props.itemId,
        new Date().toISOString().slice(0, 10),
        props.scope.outlet?.id,
        props.scope.salesChannel?.id,
      ).catch(() => null);
      return { prices, effectivePrice };
    },
  );
  const loadedState: PriceEditorState =
    result.kind === "success"
      ? {
          kind: "success",
          prices: result.value.prices,
          effectivePrice: result.value.effectivePrice,
          canManage:
            props.session?.effectivePermissions.includes("menu.manage") ??
            false,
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
  const body = (values: Readonly<Record<string, string>>) => ({
    outletId: optionalValue(values["outletId"]),
    salesChannelId: optionalValue(values["salesChannelId"]),
    price: values["price"],
    currency: values["currency"],
    taxIncluded: values["taxIncluded"] === "true",
    validFrom: values["validFrom"],
    validTo: optionalValue(values["validTo"]),
  });
  const edit = async (price: PriceEditorRowViewModel) => {
    const latest = await loadPrice(props.locale, price.id);
    const amount = window.prompt("Exact amount", latest.amount);
    if (!amount?.trim()) return;
    await mutate(() =>
      updatePrice(props.locale, latest.id, {
        ...body({
          outletId: latest.outletId ?? "",
          salesChannelId: latest.salesChannelId ?? "",
          price: amount.trim(),
          currency: latest.currency,
          taxIncluded: String(latest.taxIncluded),
          validFrom: latest.validFrom,
          validTo: latest.validTo ?? "",
        }),
        version: latest.version,
      }),
    );
  };
  return (
    <PriceEditorPage
      {...props}
      state={state}
      confirmPriceChange={(summary) =>
        window.confirm(
          `${summary.exactAmount} ${summary.currency}\n${summary.validFrom}`,
        )
      }
      onCreatePrice={(values) =>
        void mutate(() => createPrice(props.locale, props.itemId, body(values)))
      }
      onUpdatePrice={(price) => {
        void edit(price);
      }}
      onDeactivatePrice={(price) => {
        const reason = window.prompt("Deactivation reason");
        if (reason?.trim())
          void mutate(() =>
            deactivatePrice(
              props.locale,
              price.id,
              price.version,
              reason.trim(),
            ),
          );
      }}
    />
  );
}

export default PriceEditorRuntimePage;
