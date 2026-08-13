import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import type { ComplaintSummary, ComplaintsState } from "./model";
import type { ComplaintMutation } from "./api";

export function ComplaintsPage({
  locale,
  scope,
  state = { kind: "disabled" },
  selected = null,
  canManage = false,
  submitting = false,
  onSelect,
  onMutate,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ComplaintsState;
  readonly selected?: ComplaintSummary | null;
  readonly canManage?: boolean;
  readonly submitting?: boolean;
  readonly onSelect?: (complaintId: string) => Promise<void>;
  readonly onMutate?: (mutation: ComplaintMutation) => Promise<void>;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section aria-labelledby="complaints-title" className="complaints-page">
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "الشكاوى"] : ["Home", "Complaints"]}
        title={ar ? "الشكاوى" : "Complaints"}
      />
      <h1 id="complaints-title">{ar ? "الشكاوى" : "Complaints"}</h1>
      <div className="complaints-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="complaints-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{stateMessage(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <ul className="complaints-list">
              {state.complaints.map((complaint) => (
                <li key={complaint.id}>
                  <bdi>{complaint.subject}</bdi>
                  <dl>
                    <div>
                      <dt>{ar ? "الحالة" : "Status"}</dt>
                      <dd>{complaint.status}</dd>
                    </div>
                    <div>
                      <dt>{ar ? "وقت الإنشاء" : "Created"}</dt>
                      <dd>
                        <time dateTime={complaint.createdAt}>
                          {formatRiyadhInstant(complaint.createdAt, locale)}
                        </time>
                      </dd>
                    </div>
                    <div>
                      <dt>{ar ? "المعرّف" : "Identifier"}</dt>
                      <dd>
                        <bdi>{complaint.id}</bdi>
                      </dd>
                    </div>
                  </dl>
                  <button
                    disabled={onSelect === undefined}
                    onClick={() => void onSelect?.(complaint.id)}
                    type="button"
                  >
                    {ar ? "عرض التفاصيل" : "View detail"}
                  </button>
                </li>
              ))}
            </ul>
          ) : (
            <p>
              {ar
                ? "لا يتم تحميل نصوص الشكاوى أو بيانات العملاء حتى اعتماد العقد والصلاحية."
                : "Complaint text and customer data are not loaded until the contract and permission are approved."}
            </p>
          )}
        </section>
        <aside
          aria-label={ar ? "حالة التفعيل" : "Activation status"}
          className="complaints-contract"
        >
          <h2>{ar ? "حالة الوحدة" : "Module status"}</h2>
          <p>
            {state.kind === "disabled"
              ? ar
                ? "موقوفة بسياسة آمنة"
                : "Safely disabled"
              : ar
                ? "متصلة بالخادم"
                : "Backend connected"}
          </p>
          {selected === null ? null : (
            <article className="complaint-detail">
              <h3>{selected.subject}</h3>
              <p>{selected.description}</p>
              <dl>
                <div>
                  <dt>{ar ? "الفئة" : "Category"}</dt>
                  <dd>{selected.category}</dd>
                </div>
                <div>
                  <dt>{ar ? "المسؤول" : "Assignee"}</dt>
                  <dd>
                    <bdi>{selected.assignedTo ?? "—"}</bdi>
                  </dd>
                </div>
              </dl>
              {canManage && onMutate !== undefined ? (
                <div className="complaint-actions">
                  <button
                    disabled={submitting}
                    onClick={() => {
                      const body = window.prompt(ar ? "نص الرد" : "Reply text");
                      if (body?.trim())
                        void onMutate({
                          action: "reply",
                          body: body.trim(),
                          customerVisible: true,
                        });
                    }}
                    type="button"
                  >
                    {ar ? "رد" : "Reply"}
                  </button>
                  <button
                    disabled={submitting}
                    onClick={() => {
                      const assigneeUserId = window.prompt(
                        ar ? "معرّف المستخدم المسؤول" : "Assignee user ID",
                      );
                      if (assigneeUserId?.trim())
                        void onMutate({
                          action: "assign",
                          assigneeUserId: assigneeUserId.trim(),
                        });
                    }}
                    type="button"
                  >
                    {ar ? "تعيين" : "Assign"}
                  </button>
                  <button
                    disabled={submitting || selected.assignedTo === null}
                    onClick={() => void onMutate({ action: "unassign" })}
                    type="button"
                  >
                    {ar ? "إلغاء التعيين" : "Unassign"}
                  </button>
                  {(["resolve", "reject", "close"] as const).map((action) => (
                    <button
                      disabled={submitting}
                      key={action}
                      onClick={() => {
                        const reason = window.prompt(ar ? "السبب" : "Reason");
                        if (
                          reason?.trim() &&
                          window.confirm(
                            ar ? "تأكيد الإجراء؟" : "Confirm action?",
                          )
                        ) {
                          void onMutate({ action, reason: reason.trim() });
                        }
                      }}
                      type="button"
                    >
                      {action}
                    </button>
                  ))}
                </div>
              ) : null}
            </article>
          )}
        </aside>
      </div>
    </section>
  );
}

function stateMessage(kind: ComplaintsState["kind"], ar: boolean): string {
  const messages = {
    loading: ["جارٍ تحميل الشكاوى", "Loading complaints"],
    empty: ["لا توجد شكاوى", "No complaints"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching complaints"],
    "permission-limited": [
      "الوصول غير متاح",
      "Complaint access is unavailable",
    ],
    validation: ["تعذر التحقق من الطلب", "The request could not be validated"],
    conflict: [
      "تغيرت الشكوى على الخادم",
      "The complaint changed on the server",
    ],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة الشكاوى غير متاحة",
      "Complaint service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: [
      "إدارة الشكاوى غير متاحة",
      "Complaint management is unavailable",
    ],
    submitting: ["جارٍ إرسال الطلب", "Submitting request"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["قائمة الشكاوى", "Complaint list"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: ComplaintsState["kind"]): boolean {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}
export default ComplaintsPage;
