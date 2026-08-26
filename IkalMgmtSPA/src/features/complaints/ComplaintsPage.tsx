import {
  requestConfirmation,
  requestTextInput,
} from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import {
  permittedComplaintActions,
  type ComplaintAction,
  type ComplaintDetail,
  type ComplaintsState,
} from "./model";
import type { ComplaintMutation } from "./api";

export function ComplaintsPage({
  locale,
  scope,
  state = { kind: "disabled" },
  selected = null,
  canManage = false,
  submitting = false,
  attachmentError = false,
  onSelect,
  onMutate,
  onOpenAttachment,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ComplaintsState;
  readonly selected?: ComplaintDetail | null;
  readonly canManage?: boolean;
  readonly submitting?: boolean;
  readonly attachmentError?: boolean;
  readonly onSelect?: (complaintId: string) => Promise<void>;
  readonly onMutate?: (mutation: ComplaintMutation) => Promise<void>;
  readonly onOpenAttachment?: (attachmentId: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  void scope;
  const actions =
    selected === null
      ? []
      : permittedComplaintActions(selected.validActions, canManage);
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
                  <p className="complaint-snippet">
                    <bdi>{complaint.descriptionSnippet}</bdi>
                  </p>
                  <dl>
                    <div>
                      <dt>{ar ? "الحالة" : "Status"}</dt>
                      <dd>{complaint.status}</dd>
                    </div>
                    <div>
                      <dt>{ar ? "الأولوية" : "Priority"}</dt>
                      <dd>{complaint.priority}</dd>
                    </div>
                    <div>
                      <dt>{ar ? "المسؤول" : "Assignee"}</dt>
                      <dd>
                        <bdi>{complaint.assignedTo ?? "—"}</bdi>
                      </dd>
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
                    onClick={async () => void onSelect?.(complaint.id)}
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
                  <dt>{ar ? "الحالة" : "Status"}</dt>
                  <dd>{selected.status}</dd>
                </div>
                <div>
                  <dt>{ar ? "الأولوية" : "Priority"}</dt>
                  <dd>{selected.priority}</dd>
                </div>
                <div>
                  <dt>{ar ? "المسؤول" : "Assignee"}</dt>
                  <dd>
                    <bdi>{selected.assignedTo ?? "—"}</bdi>
                  </dd>
                </div>
              </dl>
              <section aria-labelledby="complaint-thread-title">
                <h4 id="complaint-thread-title">
                  {ar ? "المراسلات" : "Message thread"} ({selected.messages.length})
                </h4>
                {selected.messages.length === 0 ? (
                  <p>{ar ? "لا توجد رسائل" : "No messages"}</p>
                ) : (
                  <ol className="complaint-thread">
                    {selected.messages.map((message) => (
                      <li key={message.id}>
                        <p>
                          <span>
                            {message.customerVisible
                              ? ar
                                ? "ظاهرة للعميل"
                                : "Customer-visible"
                              : ar
                                ? "داخلية"
                                : "Staff only"}
                          </span>
                          <time dateTime={message.createdAt}>
                            {formatRiyadhInstant(message.createdAt, locale)}
                          </time>
                        </p>
                        <p>
                          <bdi>{message.body}</bdi>
                        </p>
                      </li>
                    ))}
                  </ol>
                )}
              </section>
              <section aria-labelledby="complaint-history-title">
                <h4 id="complaint-history-title">
                  {ar ? "سجل الحالة" : "Status history"} (
                  {selected.statusHistory.length})
                </h4>
                {selected.statusHistory.length === 0 ? (
                  <p>
                    {ar
                      ? "لا يوجد سجل انتقالات بعد"
                      : "No status transitions recorded yet"}
                  </p>
                ) : (
                  <ol className="complaint-history">
                    {selected.statusHistory.map((entry) => (
                      <li key={entry.id}>
                        <span>
                          {entry.fromStatus} → {entry.toStatus}
                        </span>
                        <time dateTime={entry.changedAt}>
                          {formatRiyadhInstant(entry.changedAt, locale)}
                        </time>
                      </li>
                    ))}
                  </ol>
                )}
              </section>
              <section aria-labelledby="complaint-attachments-title">
                <h4 id="complaint-attachments-title">
                  {ar ? "المرفقات" : "Attachments"} (
                  {selected.attachments.length})
                </h4>
                {selected.attachments.length === 0 ? (
                  <p>{ar ? "لا توجد مرفقات" : "No attachments"}</p>
                ) : (
                  <ul>
                    {selected.attachments.map((attachment) => (
                      <li key={attachment.id}>
                        <bdi>{attachment.filename}</bdi>{" "}
                        <span>
                          ({attachment.contentType},{" "}
                          {formatBytes(attachment.sizeBytes)},{" "}
                          {attachment.scanStatus}/{attachment.fileStatus})
                        </span>{" "}
                        {attachment.downloadable ? (
                          <button
                            disabled={onOpenAttachment === undefined}
                            onClick={async () =>
                              void onOpenAttachment?.(attachment.id)
                            }
                            type="button"
                          >
                            {ar ? "فتح المرفق" : "Open attachment"}
                          </button>
                        ) : (
                          <span>
                            {ar ? "في انتظار الفحص" : "Scan not clean"}
                          </span>
                        )}
                      </li>
                    ))}
                  </ul>
                )}
                {attachmentError ? (
                  <p role="alert">
                    {ar
                      ? "تعذر فتح المرفق"
                      : "The attachment could not be opened"}
                  </p>
                ) : null}
              </section>
              {canManage && onMutate !== undefined && actions.length > 0 ? (
                <div className="complaint-actions">
                  {actions.includes("REPLY") ? (
                    <>
                      <ActionButton
                        disabled={submitting}
                        label={ar ? "رد للعميل" : "Reply to customer"}
                        onClick={() => runReply(ar, true, onMutate)}
                      />
                      <ActionButton
                        disabled={submitting}
                        label={ar ? "ملاحظة داخلية" : "Internal note"}
                        onClick={() => runReply(ar, false, onMutate)}
                      />
                    </>
                  ) : null}
                  {actions.includes("ASSIGN") ? (
                    <ActionButton
                      disabled={submitting}
                      label={ar ? "تعيين" : "Assign"}
                      onClick={() => runAssign(ar, onMutate)}
                    />
                  ) : null}
                  {actions.includes("UNASSIGN") ? (
                    <ActionButton
                      disabled={submitting}
                      label={ar ? "إلغاء التعيين" : "Unassign"}
                      onClick={() => runUnassign(ar, onMutate)}
                    />
                  ) : null}
                  {(["resolve", "reject", "close", "reopen"] as const)
                    .filter((action) =>
                      actions.includes(action.toUpperCase() as ComplaintAction),
                    )
                    .map((action) => (
                      <ActionButton
                        disabled={submitting}
                        key={action}
                        label={actionLabel(action, ar)}
                        onClick={() => runReasonedAction(ar, action, onMutate)}
                      />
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

function ActionButton({
  label,
  disabled,
  onClick,
}: {
  readonly label: string;
  readonly disabled: boolean;
  readonly onClick: () => Promise<void>;
}) {
  return (
    <button
      disabled={disabled}
      onClick={() => {
        void onClick();
      }}
      type="button"
    >
      {label}
    </button>
  );
}

async function runReply(
  ar: boolean,
  customerVisible: boolean,
  onMutate: (mutation: ComplaintMutation) => Promise<void>,
) {
  const body = await requestTextInput({
    title: customerVisible
      ? ar
        ? "رد ظاهر للعميل"
        : "Customer-visible reply"
      : ar
        ? "ملاحظة داخلية"
        : "Internal staff note",
    consequence: customerVisible
      ? ar
        ? "سيظهر هذا الرد للعميل ويُرسل إشعار محلي دون تسجيل النص."
        : "This reply is visible to the customer and delivers a local notification without logging the text."
      : ar
        ? "تبقى هذه الملاحظة داخل الفريق ولن تظهر للعميل."
        : "This note stays staff-only and is not shown to the customer.",
    label: ar ? "نص الرد" : "Reply text",
    required: true,
  });
  if (!body?.trim()) return;
  const confirmed = await requestConfirmation({
    title: ar ? "تأكيد الإرسال" : "Confirm reply",
    consequence: customerVisible
      ? ar
        ? "سيظهر الرد في خيط العميل."
        : "The reply will appear in the customer-visible thread."
      : ar
        ? "ستُحفظ الملاحظة للموظفين فقط."
        : "The note will be stored for staff only.",
  });
  if (!confirmed) return;
  await onMutate({
    action: "reply",
    body: body.trim(),
    customerVisible,
  });
}

async function runAssign(
  ar: boolean,
  onMutate: (mutation: ComplaintMutation) => Promise<void>,
) {
  const assigneeUserId = await requestTextInput({
    title: ar ? "تعيين الشكوى" : "Assign complaint",
    consequence: ar
      ? "أدخل معرّف المستخدم الداخلي المسؤول."
      : "Enter the internal assignee user identifier.",
    label: ar ? "معرّف المستخدم المسؤول" : "Assignee user ID",
    required: true,
  });
  if (!assigneeUserId?.trim()) return;
  const confirmed = await requestConfirmation({
    title: ar ? "تأكيد التعيين" : "Confirm assignment",
    consequence: ar
      ? "سيتم تعيين الشكوى داخل النطاق الحالي."
      : "The complaint will be assigned in the current authorized scope.",
  });
  if (!confirmed) return;
  await onMutate({
    action: "assign",
    assigneeUserId: assigneeUserId.trim(),
  });
}

async function runUnassign(
  ar: boolean,
  onMutate: (mutation: ComplaintMutation) => Promise<void>,
) {
  const confirmed = await requestConfirmation({
    title: ar ? "إلغاء التعيين" : "Unassign complaint",
    consequence: ar
      ? "ستصبح الشكوى بدون مسؤول."
      : "The complaint will have no assignee.",
  });
  if (!confirmed) return;
  await onMutate({ action: "unassign" });
}

async function runReasonedAction(
  ar: boolean,
  action: "resolve" | "reject" | "close" | "reopen",
  onMutate: (mutation: ComplaintMutation) => Promise<void>,
) {
  await requestConfirmation({
    title: actionLabel(action, ar),
    consequence: actionConsequence(action, ar),
    reason: { required: true, minimumLength: 1 },
    execute: async (reason) => {
      await onMutate({ action, reason });
    },
  });
}

function actionLabel(
  action: "resolve" | "reject" | "close" | "reopen",
  ar: boolean,
): string {
  const labels = {
    resolve: ["حل", "Resolve"],
    reject: ["رفض", "Reject"],
    close: ["إغلاق", "Close"],
    reopen: ["إعادة فتح معتمدة", "Approved reopen"],
  } as const;
  return labels[action][ar ? 0 : 1];
}

function actionConsequence(
  action: "resolve" | "reject" | "close" | "reopen",
  ar: boolean,
): string {
  const messages = {
    resolve: [
      "ستنتقل الشكوى إلى حالة محلولة. السبب يُحفظ في السجل دون تسجيل نص الشكوى.",
      "The complaint will move to resolved. The reason is stored in history without logging complaint text.",
    ],
    reject: [
      "ستنتقل الشكوى إلى حالة مرفوضة.",
      "The complaint will move to rejected.",
    ],
    close: [
      "الإغلاق نهائي ولا يمكن إعادة الفتح بعده.",
      "Closure is final; the complaint cannot be reopened afterwards.",
    ],
    reopen: [
      "إعادة الفتح المعتمدة تعيد الشكوى إلى قيد المراجعة.",
      "Approved reopen returns the complaint to in review.",
    ],
  } as const;
  return messages[action][ar ? 0 : 1];
}

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${String(bytes)} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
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
