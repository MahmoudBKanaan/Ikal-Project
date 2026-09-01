import { requestTextInput } from "@shared/ui/confirmation-flow";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import type {
  ContactMessageDetailViewModel,
  ContactMessageTriageItem,
} from "./model";

export function ContactMessageQueuePage({
  locale,
  messages,
  canManage,
}: {
  readonly locale: "ar" | "en";
  readonly messages: readonly ContactMessageTriageItem[];
  readonly canManage: boolean;
}) {
  const ar = locale === "ar";
  return (
    <section className="content-workspace-page content-contact-page">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "محتوى إيكال", "رسائل التواصل"]
            : ["Home", "Ikal Content", "Contact messages"]
        }
        title={ar ? "رسائل التواصل" : "Contact messages"}
      />
      <p className="content-back-row">
        <SpaLink className="content-back-link" href="/content/ikal">
          <span aria-hidden="true">‹</span>
          {ar ? "محتوى إيكال" : "Ikal Content"}
        </SpaLink>
      </p>
      <header className="content-page-hero content-page-hero--compact">
        <div className="content-page-hero__copy">
          <span className="content-page-eyebrow">
            {ar ? "صندوق الوارد" : "Inbox"}
          </span>
          <h1>{ar ? "رسائل التواصل" : "Contact messages"}</h1>
          <p>
            {ar
              ? "راجع الرسائل الواردة بأمان، ثم افتح الرسالة المطلوبة لمعالجتها."
              : "Triage incoming messages safely, then open only the message you need to resolve."}
          </p>
        </div>
        <span className="content-count-badge">{messages.length}</span>
      </header>
      <p className="content-info-note" role="note">
        {ar
          ? "قائمة الفرز لا تعرض هوية المرسل أو نص الرسالة."
          : "The queue does not show sender identity or message body."}
      </p>
      {messages.length === 0 ? (
        <div className="content-empty-state">
          <span aria-hidden="true">✓</span>
          <h2>{ar ? "صندوق الوارد فارغ" : "Inbox is clear"}</h2>
          <p>
            {ar
              ? "لا توجد رسائل متاحة حالياً."
              : "No contact messages are available right now."}
          </p>
        </div>
      ) : (
        <ul className="content-message-list">
          {messages.map((message) => (
            <li key={message.id}>
              <div>
                <span className="content-page-eyebrow">
                  {ar ? "رسالة" : "Message"}
                </span>
                <SpaLink href={`/content/ikal/contact-messages/${message.id}`}>
                  <bdi>{message.id}</bdi>
                </SpaLink>
                <time dateTime={message.submittedAt}>
                  {formatRiyadhInstant(message.submittedAt, locale)}
                </time>
              </div>
              <span
                className="content-status-pill"
                data-status={message.status.toLowerCase()}
              >
                {message.status}
              </span>
            </li>
          ))}
        </ul>
      )}
      {canManage ? null : (
        <p className="content-state-surface" role="status">
          {ar
            ? "حل الرسائل يتطلب صلاحية إدارة المحتوى."
            : "Resolving messages requires content management permission."}
        </p>
      )}
    </section>
  );
}

export function ContactMessageDetailPage({
  locale,
  detail,
  submitting,
  canManage,
  onResolve,
}: {
  readonly locale: "ar" | "en";
  readonly detail: ContactMessageDetailViewModel | null;
  readonly submitting: boolean;
  readonly canManage: boolean;
  readonly onResolve: (id: string, note: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  return (
    <section className="content-workspace-page content-contact-page">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "محتوى إيكال", "رسائل التواصل"]
            : ["Home", "Ikal Content", "Contact messages"]
        }
        title={ar ? "تفاصيل الرسالة" : "Message detail"}
      />
      <p className="content-back-row">
        <SpaLink
          className="content-back-link"
          href="/content/ikal/contact-messages"
        >
          <span aria-hidden="true">‹</span>
          {ar ? "قائمة الرسائل" : "Message queue"}
        </SpaLink>
      </p>
      <header className="content-page-hero content-page-hero--compact">
        <div className="content-page-hero__copy">
          <span className="content-page-eyebrow">
            {ar ? "مراجعة آمنة" : "Secure review"}
          </span>
          <h1>{ar ? "تفاصيل الرسالة" : "Message detail"}</h1>
          <p>
            {ar
              ? "تظهر بيانات المرسل ونص الرسالة في هذه الصفحة فقط."
              : "Sender details and message content are shown only on this detail page."}
          </p>
        </div>
      </header>
      {detail === null ? (
        <p className="content-state-surface" role="status">
          {ar ? "جارٍ التحميل…" : "Loading…"}
        </p>
      ) : (
        <article className="content-message-detail">
          <header className="content-record-heading">
            <div>
              <span className="content-page-eyebrow">
                {ar ? "الموضوع" : "Subject"}
              </span>
              <h2>{detail.subject}</h2>
            </div>
            <span
              className="content-status-pill"
              data-status={detail.status.toLowerCase()}
            >
              {detail.status}
            </span>
          </header>
          <div className="content-message-body">
            <p>{detail.messageBody}</p>
          </div>
          <dl className="content-message-sender">
            <div>
              <dt>{ar ? "المرسل" : "Sender"}</dt>
              <dd>{detail.senderName}</dd>
            </div>
            <div>
              <dt>{ar ? "البريد الإلكتروني" : "Email"}</dt>
              <dd>
                <bdi>{detail.senderEmail}</bdi>
              </dd>
            </div>
          </dl>
          {detail.status === "RESOLVED" || !canManage ? null : (
            <button
              className="content-resolve-action"
              disabled={submitting}
              onClick={() => {
                void requestTextInput({
                  title: ar ? "حل الرسالة" : "Resolve message",
                  consequence: ar
                    ? "ستُعلَّم الرسالة محلولة مع ملاحظة الحل."
                    : "The message will be marked resolved with your note.",
                  label: ar ? "ملاحظة الحل" : "Resolution note",
                  required: true,
                }).then((note) => {
                  if (note?.trim()) void onResolve(detail.id, note.trim());
                });
              }}
              type="button"
            >
              {ar ? "حل الرسالة" : "Resolve message"}
            </button>
          )}
        </article>
      )}
    </section>
  );
}
