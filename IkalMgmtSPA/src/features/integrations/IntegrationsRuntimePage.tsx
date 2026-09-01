import { useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { loadBrandChoices } from "@features/brand-selector/api";
import { loadLegalEntityChoices } from "@features/legal-entity-selector/api";
import {
  clearProviderFaults,
  configureProviderFault,
  createAccount,
  deadLetterOutbox,
  loadInboxDetail,
  loadIntegrations,
  loadOutboxDetail,
  retryOutbox,
  runDevOutbox,
  updateAccount,
  type AccountDraft,
  type FaultDraft,
} from "./api";
import { integrationQueryKey, type OutboxEvent } from "./model";
import { IntegrationsPage, type IntegrationsView } from "./IntegrationsPage";
export function IntegrationsRuntimePage(p: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly view: IntegrationsView;
  readonly resourceId: string | null;
}) {
  const navigate = useNavigate(),
    [revision, setRevision] = useState(0),
    [busy, setBusy] = useState(false),
    [error, setError] = useState<string | null>(null);
  const mayRead =
      sessionHasPermission(p.session, Permission.IntegrationRead) ||
      sessionHasPermission(p.session, Permission.IntegrationManage) ||
      sessionHasPermission(p.session, Permission.PlatformOrderManage),
    mayManage =
      sessionHasPermission(p.session, Permission.IntegrationManage) ||
      sessionHasPermission(p.session, Permission.PlatformOrderManage),
    mayViewRaw = sessionHasPermission(
      p.session,
      Permission.IntegrationPayloadRawRead,
    ),
    maySimulate = sessionHasPermission(p.session, Permission.SystemDevSimulate),
    mayReadLegal = sessionHasPermission(p.session, Permission.LegalEntityRead),
    mayReadBrands = sessionHasPermission(p.session, Permission.BrandRead),
    companyId = p.scope.company?.id ?? "";
  const result = useBackendResource(
    JSON.stringify([
      integrationQueryKey(p.scope, p.locale, p.resourceId),
      revision,
      mayRead,
      mayReadLegal,
      mayReadBrands,
    ]),
    async (signal) => {
      if (!mayRead) throw new Error("permission-limited");
      const [workspace, detail, legalEntities, brands] = await Promise.all([
        loadIntegrations(p.locale, signal),
        p.resourceId
          ? p.view === "outbox-detail"
            ? loadOutboxDetail(p.locale, p.resourceId, signal)
            : p.view === "inbox-detail"
              ? loadInboxDetail(p.locale, p.resourceId, signal)
              : null
          : null,
        mayReadLegal && companyId
          ? loadLegalEntityChoices(p.locale, companyId, signal)
          : Promise.resolve([]),
        mayReadBrands && companyId
          ? loadBrandChoices(
              p.locale,
              companyId,
              p.scope.legalEntity?.id ?? null,
              signal,
            )
          : Promise.resolve([]),
      ]);
      return Object.freeze({
        workspace,
        outboxDetail: p.view === "outbox-detail" ? detail : null,
        inboxDetail: p.view === "inbox-detail" ? detail : null,
        legalEntities,
        brands,
      });
    },
  );
  if (!mayRead)
    return (
      <p role="alert">
        {p.locale === "ar"
          ? "يلزم إذن قراءة التكاملات."
          : "Integration read permission is required."}
      </p>
    );
  if (result.kind !== "success")
    return (
      <p role={result.kind === "loading" ? "status" : "alert"}>
        {result.kind === "loading"
          ? p.locale === "ar"
            ? "جارٍ تحميل التكاملات…"
            : "Loading integrations…"
          : p.locale === "ar"
            ? "تعذر تحميل التكاملات."
            : "Integrations could not be loaded."}
      </p>
    );
  const run = async <T,>(action: () => Promise<T>, to?: string) => {
    if (busy) return;
    setBusy(true);
    setError(null);
    try {
      await action();
      setRevision((v) => v + 1);
      if (to) void navigate(to);
    } catch {
      setError(
        p.locale === "ar"
          ? "تعذر تنفيذ العملية. احتُفظت المدخلات."
          : "The operation failed. Your input has been preserved.",
      );
    } finally {
      setBusy(false);
    }
  };
  const w = result.value.workspace,
    selectedAccount = p.resourceId
      ? (w.accounts.find((x) => x.id === p.resourceId) ?? null)
      : null,
    scope =
      p.scope.company?.label ??
      (p.locale === "ar" ? "نطاق الشركة" : "Company scope");
  return (
    <IntegrationsPage
      locale={p.locale}
      view={p.view}
      providers={w.providers}
      accounts={w.accounts}
      health={w.health}
      outbox={w.outbox}
      inbox={w.inbox}
      outboxDetail={result.value.outboxDetail as never}
      inboxDetail={result.value.inboxDetail as never}
      selectedAccount={selectedAccount}
      legalEntities={result.value.legalEntities}
      brands={result.value.brands}
      mayManage={mayManage}
      mayViewRaw={mayViewRaw}
      maySimulate={maySimulate}
      busy={busy}
      error={error}
      onSave={(v: AccountDraft) =>
        void run(
          () =>
            p.resourceId
              ? updateAccount(p.locale, p.resourceId, v)
              : createAccount(p.locale, v),
          "/integrations/accounts",
        )
      }
      onRetry={(v: OutboxEvent) =>
        void requestConfirmation({
          title: p.locale === "ar" ? "إعادة حدث Outbox" : "Retry outbox event",
          consequence:
            p.locale === "ar"
              ? "ستتم جدولة محاولة جديدة بالمفتاح نفسه لمنع التأثير المكرر."
              : "A new attempt will be scheduled with the same event identity to prevent duplicate effects.",
          scope,
          execute: () => run(() => retryOutbox(p.locale, v.id)),
        })
      }
      onDeadLetter={(v: OutboxEvent) =>
        void requestConfirmation({
          title:
            p.locale === "ar" ? "نقل إلى الرسائل الميتة" : "Dead-letter event",
          consequence:
            p.locale === "ar"
              ? "سيتوقف النشر الآلي حتى إعادة محاولة صريحة."
              : "Automatic publication will stop until an explicit retry.",
          scope,
          reason: { required: true, minimumLength: 3 },
          execute: (reason) =>
            run(() => deadLetterOutbox(p.locale, v.id, reason)),
        })
      }
      onFault={(v: FaultDraft) =>
        void requestConfirmation({
          title:
            p.locale === "ar" ? "تفعيل عطل مزود" : "Activate provider fault",
          consequence:
            p.locale === "ar"
              ? "ستفشل الاستدعاءات المطابقة في بيئة التطوير."
              : "Matching provider calls will fail in the development environment.",
          scope,
          execute: () => run(() => configureProviderFault(p.locale, v)),
        })
      }
      onClearFaults={(provider) =>
        void requestConfirmation({
          title:
            p.locale === "ar" ? "مسح أعطال المزود" : "Clear provider faults",
          consequence:
            p.locale === "ar"
              ? "ستعود الاستدعاءات اللاحقة إلى سلوك المزود المحلي."
              : "Subsequent calls return to the local provider behavior.",
          scope,
          execute: () => run(() => clearProviderFaults(p.locale, provider)),
        })
      }
      onRunOutbox={() =>
        void requestConfirmation({
          title: p.locale === "ar" ? "تشغيل Outbox" : "Run outbox",
          consequence:
            p.locale === "ar"
              ? "ستُعالج الآن الأحداث المستحقة مرة واحدة."
              : "Due events will be processed once now.",
          scope,
          execute: () => run(() => runDevOutbox(p.locale)),
        })
      }
    />
  );
}
export default IntegrationsRuntimePage;
