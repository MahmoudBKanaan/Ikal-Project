import { useState } from "react";
import { Link } from "react-router-dom";
import type { CurrentScope } from "@shared/scope/current-scope";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { PageMeta } from "@shared/ui/PageMeta";
import { UnderDevelopmentCard } from "@shared/ui/UnderDevelopmentCard";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import {
  hrRequestAccess,
  maskedHrRequestListTitle,
  type HrRequestDetailViewModel,
  type HrRequestViewModel,
} from "./model";

interface Props {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly permissions: ReadonlySet<string>;
  readonly view: "queue" | "detail";
  readonly underDevelopment?: boolean;
  readonly requests: readonly HrRequestViewModel[];
  readonly detail: HrRequestDetailViewModel | null;
  readonly loading: boolean;
  readonly submitting: boolean;
  readonly error: string | null;
  readonly onApprove: (id: string, reason: string) => Promise<void>;
  readonly onReject: (id: string, reason: string) => Promise<void>;
  readonly onMessage: (id: string, body: string) => Promise<void>;
}

export function HrRequestsPage(props: Props) {
  const ar = props.locale === "ar";
  void props.scope;
  return (
    <section aria-busy={props.loading || props.submitting}>
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "الطلبات"]
            : ["Home", "HR", "Requests"]
        }
        title={ar ? "طلبات الموارد البشرية" : "HR Requests"}
      />
      <h1>
        {props.view === "detail"
          ? ar
            ? "تفاصيل طلب الموارد البشرية"
            : "HR request detail"
          : ar
            ? "طلبات الموارد البشرية"
            : "HR Requests"}
      </h1>
      {props.underDevelopment ? (
        <UnderDevelopmentCard
          locale={props.locale}
          testId="hr-requests-development-card"
        />
      ) : (
        <>
          {props.error ? <p role="alert">{props.error}</p> : null}
          {props.loading ? (
            <p role="status">{ar ? "جارٍ التحميل" : "Loading"}</p>
          ) : null}
          {props.view === "queue" ? (
            <Queue {...props} />
          ) : props.detail ? (
            <Detail {...props} detail={props.detail} />
          ) : !props.loading ? (
            <p>{ar ? "الطلب غير متاح" : "Request unavailable"}</p>
          ) : null}
        </>
      )}
    </section>
  );
}

function Queue(props: Props) {
  const ar = props.locale === "ar";
  return props.requests.length === 0 ? (
    <p>{ar ? "لا توجد طلبات" : "No HR requests"}</p>
  ) : (
    <table>
      <caption className="sr-only">
        {ar ? "قائمة الطلبات" : "HR request list"}
      </caption>
      <thead>
        <tr>
          <th>{ar ? "النوع" : "Type"}</th>
          <th>{ar ? "العنوان" : "Title"}</th>
          <th>{ar ? "الحالة" : "Status"}</th>
          <th>{ar ? "وقت التقديم" : "Submitted"}</th>
        </tr>
      </thead>
      <tbody>
        {props.requests.map((request) => (
          <tr key={request.id}>
            <td>{operationalValueLabel(request.type, ar)}</td>
            <td>
              <Link to={`/hr/requests/${request.id}`}>
                {maskedHrRequestListTitle(props.locale)}
              </Link>
            </td>
            <td>{operationalValueLabel(request.status, ar)}</td>
            <td>{formatRiyadhInstant(request.createdAt, props.locale)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function Detail(props: Props & { readonly detail: HrRequestDetailViewModel }) {
  const { detail } = props;
  const ar = props.locale === "ar";
  const access = hrRequestAccess(props.permissions);
  const [decision, setDecision] = useState<"approve" | "reject" | null>(null);
  return (
    <article>
      <header>
        <h2>{detail.request.title}</h2>
        <p>{detail.request.description}</p>
        <p>
          {operationalValueLabel(detail.request.type, ar)} —{" "}
          {operationalValueLabel(detail.request.status, ar)}
        </p>
      </header>
      <section aria-labelledby="employee-context">
        <h2 id="employee-context">
          {ar ? "سياق الموظف ومقدم الطلب" : "Employee and requester context"}
        </h2>
        <p>
          {ar ? detail.employee.fullNameAr : detail.employee.fullNameEn} —{" "}
          <bdi>{detail.employee.employeeNumber}</bdi>
        </p>
        <p>
          {detail.requester.displayName} ({detail.requester.userType})
        </p>
      </section>
      <section aria-labelledby="conversation">
        <h2 id="conversation">{ar ? "المحادثة" : "Conversation"}</h2>
        {detail.messages.length === 0 ? (
          <p>{ar ? "لا توجد رسائل" : "No messages"}</p>
        ) : (
          <ol>
            {detail.messages.map((message) => (
              <li key={message.id}>
                <p>{message.body}</p>
                <small>
                  <bdi>{message.authorUserId}</bdi> —{" "}
                  {formatRiyadhInstant(message.createdAt, props.locale)}
                </small>
              </li>
            ))}
          </ol>
        )}
        {access.mayManage && detail.request.status === "PENDING" ? (
          <form
            onSubmit={(event) => {
              event.preventDefault();
              const data = new FormData(event.currentTarget);
              const body = toText(data.get("body")).trim();
              if (body) void props.onMessage(detail.request.id, body);
              event.currentTarget.reset();
            }}
          >
            <label>
              {ar ? "رد الإدارة" : "Management reply"}
              <textarea name="body" maxLength={4000} required />
            </label>
            <button disabled={props.submitting} type="submit">
              {ar ? "إرسال الرد" : "Send reply"}
            </button>
          </form>
        ) : null}
      </section>
      <section aria-labelledby="history">
        <h2 id="history">
          {ar ? "السجل غير القابل للتعديل" : "Immutable history"}
        </h2>
        <ol>
          {detail.history.map((event) => (
            <li key={event.id}>
              <strong>{operationalValueLabel(event.eventType, ar)}</strong>{" "}
              {event.fromStatus === null
                ? "—"
                : operationalValueLabel(event.fromStatus, ar)}{" "}
              → {operationalValueLabel(event.toStatus, ar)}
              <p>{event.reason}</p>
              <small>
                <bdi>{event.actorUserId}</bdi> —{" "}
                {formatRiyadhInstant(event.occurredAt, props.locale)}
              </small>
            </li>
          ))}
        </ol>
      </section>
      {access.mayManage && detail.request.status === "PENDING" ? (
        <div>
          <button
            onClick={() => {
              setDecision("approve");
            }}
            type="button"
          >
            {ar ? "موافقة" : "Approve"}
          </button>
          <button
            onClick={() => {
              setDecision("reject");
            }}
            type="button"
          >
            {ar ? "رفض" : "Reject"}
          </button>
        </div>
      ) : null}
      {decision ? (
        <div aria-modal="true" role="dialog" aria-labelledby="decision-title">
          <h2 id="decision-title">
            {decision === "approve"
              ? ar
                ? "سبب الموافقة"
                : "Approval reason"
              : ar
                ? "سبب الرفض"
                : "Rejection reason"}
          </h2>
          <form
            onSubmit={(event) => {
              event.preventDefault();
              const reason = toText(
                new FormData(event.currentTarget).get("reason"),
              ).trim();
              if (!reason) return;
              void (decision === "approve"
                ? props.onApprove(detail.request.id, reason)
                : props.onReject(detail.request.id, reason));
              setDecision(null);
            }}
          >
            <label>
              {ar ? "السبب" : "Reason"}
              <textarea name="reason" maxLength={2000} required />
            </label>
            <button disabled={props.submitting} type="submit">
              {ar ? "تأكيد" : "Confirm"}
            </button>
            <button
              onClick={() => {
                setDecision(null);
              }}
              type="button"
            >
              {ar ? "إلغاء" : "Cancel"}
            </button>
          </form>
        </div>
      ) : null}
    </article>
  );
}

export default HrRequestsPage;
import { toText } from "@shared/api/adapters/value-coercion";
