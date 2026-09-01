import { useCallback, useEffect, useId, useRef, useState } from "react";

import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import { createSafeSupportReference } from "@shared/api/client/support-reference";
import { HttpTransportError } from "@shared/api/client/transport-state";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import type { RuntimeFailureKind } from "@shared/api/runtime-failure";
import { useBoundedPolling } from "@shared/api/use-bounded-polling";
import { ServerNotificationBadge } from "@shared/ui/ServerNotificationBadge";
import { SpaLink } from "@shared/ui/SpaLink";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import {
  loadRecentTopBarAlerts,
  loadTopBarAlertSummary,
  resolveTopBarAlert,
  type TopBarAlertItem,
  type TopBarAlertSummary,
} from "./top-bar-alerts-api";

type LoadState = "idle" | "loading" | "success" | "error";

interface AlertLoadFailure {
  readonly kind: RuntimeFailureKind;
  readonly status: number | null;
  readonly requestId: string | null;
  readonly correlationId: string | null;
}

export function TopBarAlerts({
  enabled,
  canResolve = false,
  locale,
}: {
  readonly enabled: boolean;
  readonly canResolve?: boolean;
  readonly locale: "ar" | "en";
}) {
  const ar = locale === "ar";
  const panelId = useId();
  const titleId = `${panelId}-title`;
  const rootRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const closeRef = useRef<HTMLButtonElement>(null);
  const wasEnabledRef = useRef(enabled);
  const [open, setOpen] = useState(false);
  const [summary, setSummary] = useState<TopBarAlertSummary | null>(null);
  const [summaryState, setSummaryState] = useState<LoadState>("idle");
  const [alerts, setAlerts] = useState<readonly TopBarAlertItem[]>([]);
  const [alertsState, setAlertsState] = useState<LoadState>("idle");
  const [alertsFailure, setAlertsFailure] = useState<AlertLoadFailure | null>(
    null,
  );
  const [retryGeneration, setRetryGeneration] = useState(0);

  const refreshSummary = useCallback(
    async (signal: AbortSignal) => {
      try {
        const value = await loadTopBarAlertSummary(locale, signal);
        if (signal.aborted) return;
        setSummary(value);
        setSummaryState("success");
      } catch (error) {
        if (signal.aborted) return;
        runtimeFailureKind(error);
        setSummaryState("error");
      }
    },
    [locale],
  );

  useEffect(() => {
    const permissionWasLost = wasEnabledRef.current && !enabled;
    wasEnabledRef.current = enabled;
    if (permissionWasLost) {
      queueMicrotask(() => {
        setOpen(false);
        setSummary(null);
        setSummaryState("idle");
        setAlerts([]);
        setAlertsState("idle");
        setAlertsFailure(null);
      });
    }
  }, [enabled]);

  useEffect(() => {
    if (!enabled) return;
    const controller = new AbortController();
    queueMicrotask(() => {
      if (!controller.signal.aborted) void refreshSummary(controller.signal);
    });
    return () => {
      controller.abort();
    };
  }, [enabled, refreshSummary, retryGeneration]);

  useBoundedPolling({
    key: "top-bar-security-alerts",
    enabled,
    terminal: false,
    intervalMs: 30_000,
    maximumAttempts: 120,
    poll: refreshSummary,
  });

  useEffect(() => {
    if (!enabled || !open) return;
    const controller = new AbortController();
    void loadRecentTopBarAlerts(locale, controller.signal).then(
      (value) => {
        if (controller.signal.aborted) return;
        setAlerts(value);
        setAlertsState("success");
        setAlertsFailure(null);
      },
      (error: unknown) => {
        if (controller.signal.aborted) return;
        setAlertsFailure(alertLoadFailure(error));
        setAlertsState("error");
      },
    );
    return () => {
      controller.abort();
    };
  }, [enabled, locale, open, retryGeneration]);

  useEffect(() => {
    if (!open) return;
    closeRef.current?.focus();
    const closeFromKeyboard = (event: KeyboardEvent) => {
      if (event.key !== "Escape") return;
      setOpen(false);
      triggerRef.current?.focus();
    };
    const closeFromOutside = (event: PointerEvent) => {
      if (rootRef.current?.contains(event.target as Node) === false) {
        setOpen(false);
      }
    };
    document.addEventListener("keydown", closeFromKeyboard);
    document.addEventListener("pointerdown", closeFromOutside);
    return () => {
      document.removeEventListener("keydown", closeFromKeyboard);
      document.removeEventListener("pointerdown", closeFromOutside);
    };
  }, [open]);

  const count = summary?.count;
  const buttonLabel = !enabled
    ? ar
      ? "التنبيهات غير متاحة"
      : "Alerts unavailable"
    : count === undefined
      ? ar
        ? "التنبيهات"
        : "Alerts"
      : ar
        ? `التنبيهات: ${String(count)} غير محلول`
        : `Alerts: ${String(count)} unresolved`;

  return (
    <div className="top-bar-alerts" ref={rootRef}>
      <button
        aria-controls={open ? panelId : undefined}
        aria-expanded={open}
        aria-haspopup="dialog"
        aria-label={buttonLabel}
        disabled={!enabled}
        onClick={() => {
          if (!open) setAlertsState("loading");
          setOpen((value) => !value);
        }}
        ref={triggerRef}
        type="button"
      >
        <span aria-hidden="true">{ar ? "التنبيهات" : "Alerts"}</span>
        {summary === null ? null : (
          <ServerNotificationBadge
            aggregate={summary}
            label={ar ? "التنبيهات غير المحلولة" : "Unresolved alerts"}
          />
        )}
      </button>
      {open && enabled ? (
        <section
          aria-busy={alertsState === "loading"}
          aria-labelledby={titleId}
          className="top-bar-alerts-panel"
          id={panelId}
          role="dialog"
        >
          <header>
            <h2 id={titleId}>{ar ? "تنبيهات الأمان" : "Security alerts"}</h2>
            <button
              aria-label={ar ? "إغلاق التنبيهات" : "Close alerts"}
              onClick={() => {
                setOpen(false);
                triggerRef.current?.focus();
              }}
              ref={closeRef}
              type="button"
            >
              {ar ? "إغلاق" : "Close"}
            </button>
          </header>
          <AlertPanelContent
            alerts={alerts}
            alertsFailure={alertsFailure}
            alertsState={alertsState}
            canResolve={canResolve}
            locale={locale}
            onRetry={() => {
              setAlertsState("loading");
              setAlertsFailure(null);
              setRetryGeneration((value) => value + 1);
            }}
            summary={summary}
            summaryState={summaryState}
            onResolve={(alert) => {
              void requestConfirmation({
                title: ar ? "حل التنبيه الأمني" : "Resolve security alert",
                tone: "security",
                scope: ar
                  ? "نطاق الأمان على مستوى الشركة"
                  : "Company-wide security scope",
                consequence: ar
                  ? "أكّد ما راجعته أو الإجراء الذي اتخذته. سيُحفظ النص مع اسم منفّذ الحل ووقته في سجل الأمان."
                  : "Record what you reviewed or the action you took. This note, the resolver, and the resolution time are retained in the security audit log.",
                confirmLabel: ar ? "حل التنبيه" : "Resolve alert",
                cancelLabel: ar ? "إلغاء" : "Cancel",
                submittingLabel: ar ? "جارٍ حفظ الحل…" : "Saving resolution…",
                failureMessage: ar
                  ? "تعذر حل التنبيه. راجع أحدث البيانات وحاول مرة أخرى."
                  : "The alert could not be resolved. Review the latest data and try again.",
                reason: {
                  label: ar ? "سبب الحل" : "Resolution reason",
                  placeholder: ar
                    ? "مثال: تمت مراجعة المحاولات، وتأمين الحساب، ولم يعد هناك تهديد نشط."
                    : "Example: Reviewed the attempts, secured the account, and confirmed there is no active threat.",
                  helperText: ar
                    ? "اذكر نتيجة المراجعة والإجراء المتخذ. سيظهر هذا النص في سجل التدقيق."
                    : "Summarize the finding and mitigation. This note will appear in the audit record.",
                  required: true,
                  minimumLength: 3,
                  maximumLength: 500,
                  validationMessage: ar
                    ? "يجب أن يحتوي سبب الحل على 3 أحرف على الأقل."
                    : "Resolution reason must contain at least 3 characters.",
                },
                execute: async (reason) => {
                  await resolveTopBarAlert(locale, alert.id, reason);
                  setAlertsState("loading");
                  setRetryGeneration((value) => value + 1);
                },
              });
            }}
          />
          <footer>
            <SpaLink
              href="/audit/security-events"
              onClick={() => {
                setOpen(false);
              }}
            >
              {ar ? "عرض سجل الأمان بالكامل" : "View full security log"}
            </SpaLink>
          </footer>
        </section>
      ) : null}
    </div>
  );
}

function AlertPanelContent({
  alerts,
  alertsFailure,
  alertsState,
  canResolve,
  locale,
  onRetry,
  onResolve,
  summary,
  summaryState,
}: {
  readonly alerts: readonly TopBarAlertItem[];
  readonly alertsFailure: AlertLoadFailure | null;
  readonly alertsState: LoadState;
  readonly canResolve: boolean;
  readonly locale: "ar" | "en";
  readonly onRetry: () => void;
  readonly onResolve: (alert: TopBarAlertItem) => void;
  readonly summary: TopBarAlertSummary | null;
  readonly summaryState: LoadState;
}) {
  const ar = locale === "ar";
  if (alertsState === "loading" || alertsState === "idle") {
    return (
      <p role="status">{ar ? "جارٍ تحميل التنبيهات…" : "Loading alerts…"}</p>
    );
  }
  if (alertsState === "error") {
    return (
      <div role="alert">
        <p>
          {ar
            ? "تعذر تحميل التنبيهات بأمان."
            : "Alerts could not be loaded safely."}
        </p>
        {alertsFailure === null ? null : (
          <AlertFailureReference failure={alertsFailure} locale={locale} />
        )}
        <button onClick={onRetry} type="button">
          {ar ? "إعادة المحاولة" : "Retry"}
        </button>
      </div>
    );
  }
  return (
    <>
      {summaryState === "error" ? (
        <p role="status">
          {ar
            ? "قد يكون العدد المعروض قديمًا؛ تعذر تحديث الملخص."
            : "The displayed count may be stale; the summary could not be refreshed."}
        </p>
      ) : null}
      {alerts.length === 0 ? (
        <p>
          {ar
            ? "لا توجد تنبيهات أمان غير محلولة."
            : "No unresolved security alerts."}
        </p>
      ) : (
        <ol className="top-bar-alert-list">
          {alerts.map((alert) => (
            <li key={alert.id}>
              <strong>
                <bdi>{operationalValueLabel(alert.eventType, ar)}</bdi>
              </strong>
              <span>
                {ar ? "مستوى الخطورة:" : "Risk:"}{" "}
                <bdi>{operationalValueLabel(alert.riskLevel, ar)}</bdi>
              </span>
              <time dateTime={alert.createdAt}>
                {formatRiyadhInstant(alert.createdAt, locale)}
              </time>
              {canResolve ? (
                <button
                  onClick={() => {
                    onResolve(alert);
                  }}
                  type="button"
                >
                  {ar ? "حل" : "Resolve"}
                </button>
              ) : null}
            </li>
          ))}
        </ol>
      )}
      {summary === null ? null : (
        <small>
          {ar ? "آخر تحديث:" : "Updated:"}{" "}
          <time dateTime={summary.generatedAt}>
            {formatRiyadhInstant(summary.generatedAt, locale)}
          </time>
        </small>
      )}
    </>
  );
}

function AlertFailureReference({
  failure,
  locale,
}: {
  readonly failure: AlertLoadFailure;
  readonly locale: "ar" | "en";
}) {
  const ar = locale === "ar";
  return (
    <small className="top-bar-alerts-support-reference">
      {ar ? "نوع العطل:" : "Failure category:"} <bdi>{failure.kind}</bdi>
      {failure.status === null ? null : (
        <>
          {" "}
          ({ar ? "حالة HTTP" : "HTTP status"}: {failure.status})
        </>
      )}
      {failure.requestId === null ? null : (
        <>
          <br />
          {ar ? "معرّف الطلب:" : "Request ID:"} <bdi>{failure.requestId}</bdi>
        </>
      )}
      {failure.correlationId === null ? null : (
        <>
          <br />
          {ar ? "معرّف الارتباط:" : "Correlation ID:"}{" "}
          <bdi>{failure.correlationId}</bdi>
        </>
      )}
    </small>
  );
}

function alertLoadFailure(error: unknown): AlertLoadFailure {
  const kind = runtimeFailureKind(error);
  if (!(error instanceof HttpTransportError)) {
    return Object.freeze({
      kind,
      status: null,
      requestId: null,
      correlationId: null,
    });
  }
  const support = createSafeSupportReference(error.state.supportIds);
  return Object.freeze({
    kind,
    status: error.state.status,
    requestId: support?.requestId ?? null,
    correlationId: support?.correlationId ?? null,
  });
}
