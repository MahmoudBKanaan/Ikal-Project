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
    <section>
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "المحتوى العام", "رسائل التواصل"]
            : ["Home", "Public content", "Contact messages"]
        }
        title={ar ? "رسائل التواصل" : "Contact messages"}
      />
      <p>
        <SpaLink href="/content">{ar ? "المحتوى العام" : "Public content"}</SpaLink>
      </p>
      <h1>{ar ? "رسائل التواصل" : "Contact messages"}</h1>
      <p role="note">
        {ar
          ? "قائمة الفرز لا تعرض هوية المرسل أو نص الرسالة."
          : "The queue does not show sender identity or message body."}
      </p>
      {messages.length === 0 ? (
        <p>{ar ? "لا توجد رسائل متاحة" : "No contact messages available"}</p>
      ) : (
        <ul>
          {messages.map((message) => (
            <li key={message.id}>
              <SpaLink href={`/content/contact-messages/${message.id}`}>
                <bdi>{message.id}</bdi>
              </SpaLink>{" "}
              — {message.status} —{" "}
              {formatRiyadhInstant(message.submittedAt, locale)}
            </li>
          ))}
        </ul>
      )}
      {canManage ? null : (
        <p role="status">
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
    <section>
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "المحتوى العام", "رسائل التواصل"]
            : ["Home", "Public content", "Contact messages"]
        }
        title={ar ? "تفاصيل الرسالة" : "Message detail"}
      />
      <p>
        <SpaLink href="/content/contact-messages">
          {ar ? "قائمة الرسائل" : "Message queue"}
        </SpaLink>
      </p>
      <h1>{ar ? "تفاصيل الرسالة" : "Message detail"}</h1>
      {detail === null ? (
        <p role="status">{ar ? "جارٍ التحميل…" : "Loading…"}</p>
      ) : (
        <article>
          <h2>{detail.subject}</h2>
          <p>{detail.messageBody}</p>
          <p>
            <bdi>{detail.senderEmail}</bdi>
          </p>
          <p>{detail.senderName}</p>
          <p>{detail.status}</p>
          {detail.status === "RESOLVED" || !canManage ? null : (
            <button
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
