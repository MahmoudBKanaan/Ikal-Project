import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  hrRequestAccess,
  maskedHrRequestListTitle,
  type HrRequestViewModel,
  type HrRequestsState,
} from "./model";

export function HrRequestsPage({
  locale,
  scope,
  permissions = new Set(),
  state = { kind: "disabled" },
  onApprove,
  onReject,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly permissions?: ReadonlySet<string>;
  readonly state?: HrRequestsState;
  readonly onApprove?: (requestId: string) => void;
  readonly onReject?: (requestId: string) => void;
}) {
  const ar = locale === "ar";
  void scope;
  const access = hrRequestAccess(permissions);
  const [pendingDecision, setPendingDecision] = useState<{
    readonly action: "approve" | "reject";
    readonly requestId: string;
  } | null>(null);
  const requestDecision = (action: "approve" | "reject", requestId: string) => {
    setPendingDecision({ action, requestId });
  };
  const confirmDecision = () => {
    if (pendingDecision?.action === "approve")
      onApprove?.(pendingDecision.requestId);
    if (pendingDecision?.action === "reject")
      onReject?.(pendingDecision.requestId);
    setPendingDecision(null);
  };
  return (
    <section aria-labelledby="hr-requests-title" className="hr-requests-page">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "الطلبات"]
            : ["Home", "HR", "Requests"]
        }
        title={ar ? "طلبات الموارد البشرية" : "HR Requests"}
      />
      <h1 id="hr-requests-title">
        {ar ? "طلبات الموارد البشرية" : "HR Requests"}
      </h1>
      {state.kind === "success" ? (
        <>
          <div className="hr-requests-table-region">
            <table>
              <caption className="sr-only">
                {ar ? "قائمة طلبات الموارد البشرية" : "HR request list"}
              </caption>
              <thead>
                <tr>
                  <th>{ar ? "المعرّف" : "ID"}</th>
                  <th>{ar ? "النوع" : "Type"}</th>
                  <th>{ar ? "العنوان" : "Title"}</th>
                  <th>{ar ? "الحالة" : "Status"}</th>
                  <th>{ar ? "تاريخ الإنشاء" : "Created"}</th>
                  <th>{ar ? "الإجراءات" : "Actions"}</th>
                </tr>
              </thead>
              <tbody>
                {state.requests.map((request) => (
                  <RequestRow
                    access={access}
                    key={request.id}
                    locale={locale}
                    onDecision={requestDecision}
                    request={request}
                  />
                ))}
              </tbody>
            </table>
          </div>
          <div className="hr-requests-cards">
            {state.requests.map((request) => (
              <RequestCard
                access={access}
                key={request.id}
                locale={locale}
                onDecision={requestDecision}
                request={request}
              />
            ))}
          </div>
        </>
      ) : (
        <div
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          aria-live="polite"
          className="hr-requests-state"
          role={isError(state.kind) ? "alert" : "status"}
        >
          <h2>{stateMessage(state.kind, ar)}</h2>
        </div>
      )}
      {pendingDecision !== null ? (
        <div
          aria-labelledby="hr-request-confirm-title"
          aria-modal="true"
          className="hr-request-confirm"
          role="dialog"
        >
          <h2 id="hr-request-confirm-title">
            {pendingDecision.action === "approve"
              ? ar
                ? "تأكيد الموافقة"
                : "Confirm approval"
              : ar
                ? "تأكيد الرفض"
                : "Confirm rejection"}
          </h2>
          <p>
            {ar
              ? "سيتم إرسال هذا القرار إلى الخادم. لا يدعم العقد الحالي سببًا أو ردًا."
              : "This decision will be sent to the server. The current contract does not support a reason or reply."}
          </p>
          <bdi>{pendingDecision.requestId}</bdi>
          <div className="hr-request-actions">
            <button onClick={confirmDecision} type="button">
              {ar ? "تأكيد" : "Confirm"}
            </button>
            <button
              onClick={() => {
                setPendingDecision(null);
              }}
              type="button"
            >
              {ar ? "إلغاء" : "Cancel"}
            </button>
          </div>
        </div>
      ) : null}
    </section>
  );
}

function RequestRow({
  request,
  locale,
  access,
  onDecision,
}: RequestPresentationProps) {
  return (
    <tr>
      <td>
        <bdi>{request.id}</bdi>
      </td>
      <td>{request.type}</td>
      <td>{maskedHrRequestListTitle(locale)}</td>
      <td>{request.status}</td>
      <td>{formatRiyadhInstant(request.createdAt, locale)}</td>
      <td>
        <RequestActions {...{ request, locale, access, onDecision }} />
      </td>
    </tr>
  );
}

function RequestCard(props: RequestPresentationProps) {
  const { request, locale } = props;
  const ar = locale === "ar";
  return (
    <article>
      <h2>{maskedHrRequestListTitle(locale)}</h2>
      <dl>
        <dt>{ar ? "المعرّف" : "ID"}</dt>
        <dd>
          <bdi>{request.id}</bdi>
        </dd>
        <dt>{ar ? "النوع" : "Type"}</dt>
        <dd>{request.type}</dd>
        <dt>{ar ? "الحالة" : "Status"}</dt>
        <dd>{request.status}</dd>
        <dt>{ar ? "تاريخ الإنشاء" : "Created"}</dt>
        <dd>{formatRiyadhInstant(request.createdAt, locale)}</dd>
      </dl>
      <RequestActions {...props} />
    </article>
  );
}

interface RequestPresentationProps {
  readonly request: HrRequestViewModel;
  readonly locale: "ar" | "en";
  readonly access: ReturnType<typeof hrRequestAccess>;
  readonly onDecision: (
    action: "approve" | "reject",
    requestId: string,
  ) => void;
}

function RequestActions({
  request,
  locale,
  access,
  onDecision,
}: RequestPresentationProps) {
  if (!access.mayManage || request.status !== "PENDING") return null;
  const ar = locale === "ar";
  return (
    <div className="hr-request-actions">
      <button
        onClick={() => {
          onDecision("approve", request.id);
        }}
        type="button"
      >
        {ar ? "موافقة" : "Approve"}
      </button>
      <button
        onClick={() => {
          onDecision("reject", request.id);
        }}
        type="button"
      >
        {ar ? "رفض" : "Reject"}
      </button>
    </div>
  );
}

function stateMessage(
  kind: Exclude<HrRequestsState["kind"], "success">,
  ar: boolean,
) {
  const messages = {
    loading: ["جارٍ تحميل الطلبات", "Loading requests"],
    empty: ["لا توجد طلبات", "No HR requests"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching requests"],
    "permission-limited": ["الوصول غير متاح", "Access is unavailable"],
    validation: ["تعذر التحقق من الطلب", "The request could not be validated"],
    conflict: ["تغير الطلب على الخادم", "The request changed on the server"],
    "stale-version": ["البيانات المعروضة قديمة", "The displayed data is stale"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": ["الخدمة غير متاحة", "The service is unavailable"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["الوحدة غير مفعّلة", "The module is disabled"],
    submitting: ["جارٍ إرسال الإجراء", "Submitting action"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isError(kind: Exclude<HrRequestsState["kind"], "success">) {
  return [
    "validation",
    "conflict",
    "stale-version",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

export default HrRequestsPage;
