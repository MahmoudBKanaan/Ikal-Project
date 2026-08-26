import { useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import type { CurrentScope } from "@shared/scope/current-scope";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { loadPlatformOrder, runPlatformOrderAction } from "./api";
import {
  platformOrderQueryKey,
  type PlatformOrderDetail,
  type PlatformOrderSummary,
  type PlatformOrderView,
} from "./model";
import { PlatformOrdersPage } from "./PlatformOrdersPage";

export function PlatformOrdersRuntimePage({
  locale,
  scope,
  session,
  view,
  platformOrderId = null,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly view: PlatformOrderView;
  readonly platformOrderId?: string | null;
}) {
  const [revision, setRevision] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const allowed = sessionHasPermission(session, Permission.PlatformOrderManage);
  const rawAuthorized = sessionHasPermission(
    session,
    Permission.IntegrationPayloadRawRead,
  );
  const resource = useBackendResource<
    readonly PlatformOrderSummary[] | PlatformOrderDetail
  >(
    JSON.stringify([
      ...platformOrderQueryKey(scope, view, platformOrderId),
      revision,
      allowed,
    ]),
    (signal) => {
      if (!allowed) return Promise.reject(new Error("permission-limited"));
      if (view === "queue") return Promise.resolve([]);
      return loadPlatformOrder(locale, platformOrderId ?? "", signal);
    },
  );
  if (!allowed)
    return (
      <p role="alert">
        {locale === "ar"
          ? "صلاحية إدارة طلبات المنصات مطلوبة."
          : "Platform-order management permission is required."}
      </p>
    );
  if (resource.kind !== "success")
    return (
      <p role={resource.kind === "loading" ? "status" : "alert"}>
        {resource.kind === "loading"
          ? locale === "ar"
            ? "جارٍ تحميل الطلبات"
            : "Loading platform orders"
          : locale === "ar"
            ? "تعذر تحميل الطلبات"
            : "Platform orders could not be loaded"}
      </p>
    );

  const action = async (operation: "map" | "reprocess") => {
    if (platformOrderId === null) return;
    const confirmed = await requestConfirmation({
      title:
        operation === "map" ? "Map platform order" : "Reprocess platform order",
      consequence:
        operation === "map"
          ? "Create one authoritative, backend-priced order from the validated provider event."
          : "Explicitly retry a failed mapping. Duplicate and out-of-order events remain blocked.",
      scope: scope.company?.label ?? "Platform orders",
    });
    if (!confirmed) return;
    setSubmitting(true);
    setError(null);
    try {
      await runPlatformOrderAction(locale, platformOrderId, operation);
      setRevision((value) => value + 1);
    } catch {
      setError(
        locale === "ar"
          ? "فشلت العملية ولم تتم إعادة المحاولة تلقائياً."
          : "Operation failed and was not retried automatically.",
      );
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <>
      {error === null ? null : <p role="alert">{error}</p>}
      <PlatformOrdersPage
        locale={locale}
        view={view}
        data={resource.value}
        rawAuthorized={rawAuthorized}
        submitting={submitting}
        onAction={action}
      />
    </>
  );
}

export default PlatformOrdersRuntimePage;
