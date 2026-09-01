import { useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { taxQueryKey, type VatReport, type ZatcaSubmission } from "./model";
import {
  loadTaxWorkspace,
  createTaxCode,
  updateTaxCode,
  updateProfile,
  generateReport,
  finalizeReport,
  validateInvoice,
  submitInvoice,
  injectResult,
  retrySubmission,
  type TaxCodeDraft,
  type ProfileDraft,
  type ReportDraft,
} from "./api";
import { TaxSimulatorPage, type TaxView } from "./TaxSimulatorPage";
export function TaxSimulatorRuntimePage(p: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly view?: TaxView;
  readonly submissionId?: string | null;
}) {
  const navigate = useNavigate();
  const legal = p.scope.legalEntity?.id ?? null;
  const [revision, setRevision] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [lastSubmission, setLastSubmission] = useState<ZatcaSubmission | null>(
    null,
  );
  const view = p.view ?? "invoices";
  const result = useBackendResource(
    JSON.stringify([
      taxQueryKey(p.scope, p.locale, p.submissionId ?? null),
      view,
      revision,
    ]),
    (signal) =>
      legal
        ? loadTaxWorkspace(
            p.locale,
            legal,
            p.submissionId ?? null,
            view,
            signal,
          )
        : Promise.reject(new Error("legal-entity-scope-required")),
  );
  if (!legal) {
    const ar = p.locale === "ar";
    return (
      <section className="compliance-page compliance-runtime-page">
        <section className="compliance-runtime-state" role="alert">
          <span aria-hidden="true" className="compliance-runtime-state__icon">
            ◇
          </span>
          <div>
            <span className="compliance-eyebrow">
              {ar ? "النطاق مطلوب" : "Scope required"}
            </span>
            <h1>{ar ? "اختر كياناً قانونياً" : "Select a legal entity"}</h1>
            <p>
              {ar
                ? "اختر كياناً قانونياً من محدد النطاق لفتح مساحة محاكاة الضريبة وهيئة الزكاة والضريبة والجمارك."
                : "Choose a legal entity from the scope selector to open the VAT and ZATCA simulation workspace."}
            </p>
          </div>
        </section>
      </section>
    );
  }
  if (result.kind !== "success") {
    const ar = p.locale === "ar";
    const loading = result.kind === "loading";
    return (
      <section className="compliance-page compliance-runtime-page">
        <section
          className={`compliance-runtime-state ${loading ? "is-loading" : "is-error"}`}
          role={loading ? "status" : "alert"}
        >
          <span aria-hidden="true" className="compliance-runtime-state__icon">
            {loading ? "◌" : "!"}
          </span>
          <div>
            <span className="compliance-eyebrow">
              {loading
                ? ar
                  ? "جارٍ التحميل"
                  : "Loading"
                : ar
                  ? "تعذر الاتصال"
                  : "Connection issue"}
            </span>
            <h1>
              {loading
                ? ar
                  ? "نجهّز مساحة الامتثال"
                  : "Preparing your compliance workspace"
                : ar
                  ? "تعذر تحميل مساحة الامتثال"
                  : "Compliance workspace could not be loaded"}
            </h1>
            <p>
              {loading
                ? ar
                  ? "يتم الآن تحميل الفواتير والرموز والتقارير."
                  : "Invoices, tax codes, and reports are loading now."
                : ar
                  ? "تحقق من اتصال خدمة الضريبة ثم أعد المحاولة."
                  : "Check the tax service connection, then try again."}
            </p>
          </div>
        </section>
      </section>
    );
  }
  const run = async <T,>(action: () => Promise<T>, after?: (v: T) => void) => {
    if (busy) return;
    setBusy(true);
    setError(null);
    try {
      const value = await action();
      after?.(value);
      setRevision((v) => v + 1);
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
  const scope = p.scope.legalEntity?.label ?? "Legal entity";
  return (
    <TaxSimulatorPage
      locale={p.locale}
      view={view}
      workspace={result.value}
      legalEntityId={legal}
      busy={busy}
      error={error}
      currentSubmission={lastSubmission ?? result.value.selectedSubmission}
      onSaveCode={(id: string | null, v: TaxCodeDraft) =>
        void run(() =>
          id ? updateTaxCode(p.locale, id, v) : createTaxCode(p.locale, v),
        )
      }
      onSaveProfile={(id: string, v: ProfileDraft) =>
        void run(() => updateProfile(p.locale, id, v))
      }
      onGenerate={(v: ReportDraft) =>
        void run(() => generateReport(p.locale, v))
      }
      onFinalize={(v: VatReport) =>
        void requestConfirmation({
          title: "Finalize VAT report",
          consequence:
            "Freeze this development VAT-report snapshot. It remains a simulator artifact, not a statutory filing.",
          scope,
          execute: () => run(() => finalizeReport(p.locale, v.id)),
        })
      }
      onValidate={(id: string) =>
        void run(() => validateInvoice(p.locale, id), setLastSubmission)
      }
      onSubmit={(id: string) =>
        void requestConfirmation({
          title: "Submit to ZATCA simulator",
          consequence:
            "Create a development-only submission. No data is sent to ZATCA.",
          scope,
          execute: () =>
            run(
              () => submitInvoice(p.locale, id),
              (value) => {
                setLastSubmission(value);
                if (value.id) {
                  void navigate(`/finance/tax/submissions/${value.id}`);
                }
              },
            ),
        })
      }
      onOutcome={(id: string, outcome: string) =>
        void run(() => injectResult(p.locale, id, outcome), setLastSubmission)
      }
      onRetry={(id: string) =>
        void requestConfirmation({
          title: "Retry simulated submission",
          consequence:
            "Create a new simulator attempt for a delayed or timed-out submission.",
          scope,
          execute: () =>
            run(() => retrySubmission(p.locale, id), setLastSubmission),
        })
      }
    />
  );
}
export default TaxSimulatorRuntimePage;
