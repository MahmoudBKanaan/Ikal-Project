import { useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import type { CurrentScope } from "@shared/scope/current-scope";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import {
  completeStockCount,
  createAdjustment,
  createTransfer,
  loadInventory,
  recordStockCountLine,
  startStockCount,
  type AdjustmentInput,
  type TransferInput,
} from "./api";
import { InventoryPage } from "./InventoryPage";
import { inventoryQueryKey, type InventorySection } from "./model";

export function InventoryRuntimePage({
  locale,
  scope,
  session,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [section, setSection] = useState<InventorySection>("balances");
  const [revision, setRevision] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [mutationError, setMutationError] = useState<string | null>(null);
  const canRead = sessionHasPermission(session, Permission.InventoryRead);
  const canManage = sessionHasPermission(session, Permission.InventoryManage);
  const result = useBackendResource(
    JSON.stringify([inventoryQueryKey(scope, locale), revision, canRead]),
    (signal) =>
      canRead
        ? loadInventory(locale, signal)
        : Promise.reject(new Error("permission-limited")),
  );

  if (!canRead) {
    return (
      <p role="alert">
        {locale === "ar"
          ? "لا تملك صلاحية قراءة المخزون."
          : "Inventory read permission is required."}
      </p>
    );
  }
  if (result.kind !== "success") {
    return (
      <p
        aria-busy={result.kind === "loading"}
        role={result.kind === "loading" ? "status" : "alert"}
      >
        {message(result.kind, locale === "ar")}
      </p>
    );
  }

  const run = async (
    title: string,
    consequence: string,
    action: () => Promise<void>,
  ) => {
    const confirmed = await requestConfirmation({
      title,
      consequence,
      scope:
        scope.kitchen?.label ??
        scope.outlet?.label ??
        scope.company?.label ??
        "Inventory scope",
    });
    if (!confirmed) return;
    setSubmitting(true);
    setMutationError(null);
    try {
      await action();
      setRevision((value) => value + 1);
    } catch (error) {
      setMutationError(
        locale === "ar"
          ? "تعذر تنفيذ عملية المخزون. احتُفظت المدخلات للمراجعة."
          : "The inventory operation failed. Review and reapply the submitted values.",
      );
      throw error;
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      {mutationError === null ? null : <p role="alert">{mutationError}</p>}
      <InventoryPage
        canManage={canManage}
        data={result.value}
        locale={locale}
        onAdjust={(input: AdjustmentInput) =>
          run(
            "Post stock adjustment",
            `Post a permanent ${input.quantityDelta} movement. Reason: ${input.reason}`,
            () => createAdjustment(locale, input),
          )
        }
        onCompleteCount={(countId) =>
          run(
            "Complete stock count",
            "Post every count variance as an immutable reconciliation movement and close this count.",
            () => completeStockCount(locale, countId),
          )
        }
        onRecordCount={(countId, input) =>
          run(
            "Record counted quantity",
            `Save counted quantity ${input.countedQuantity}; it will not affect balance until the count is completed.`,
            () => recordStockCountLine(locale, countId, input),
          )
        }
        onSectionChange={setSection}
        onStartCount={(locationId) =>
          run(
            "Start stock count",
            "Open a controlled count for this location. Balances remain movement-derived.",
            () => startStockCount(locale, locationId),
          )
        }
        onTransfer={(input: TransferInput) =>
          run(
            "Transfer stock",
            `Post linked outbound and inbound movements. Reason: ${input.reason}`,
            () => createTransfer(locale, input),
          )
        }
        section={section}
        submitting={submitting}
      />
    </>
  );
}

function message(kind: string, ar: boolean) {
  if (kind === "loading")
    return ar ? "جارٍ تحميل المخزون" : "Loading inventory";
  if (kind === "offline")
    return ar ? "أنت غير متصل بالإنترنت" : "You are offline";
  if (kind === "rate-limited")
    return ar ? "طلبات كثيرة جدًا" : "Too many requests";
  if (kind === "conflict")
    return ar ? "تعارض في بيانات المخزون" : "Inventory data conflict";
  return ar ? "تعذر تحميل المخزون" : "Inventory could not be loaded";
}

export default InventoryRuntimePage;
