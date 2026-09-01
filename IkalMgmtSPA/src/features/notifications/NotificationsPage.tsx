import { useMemo, useState, type SyntheticEvent } from "react";
import { Link } from "react-router-dom";
import type { UserDirectoryRow } from "@features/users/model";
import { PageMeta } from "@shared/ui/PageMeta";
import type { SendDraft, TemplateDraft } from "./api";
import type {
  DeliveryAttempt,
  NotificationDispatch,
  NotificationTemplate,
  Preview,
} from "./model";

export type NotificationsView =
  "templates" | "template" | "editor" | "preview" | "send" | "history";
export function NotificationsPage(p: {
  readonly locale: "ar" | "en";
  readonly view: NotificationsView;
  readonly templates: readonly NotificationTemplate[];
  readonly selected: NotificationTemplate | null;
  readonly history: readonly NotificationDispatch[];
  readonly attempts: readonly DeliveryAttempt[];
  readonly users: readonly UserDirectoryRow[];
  readonly busy: boolean;
  readonly error: string | null;
  readonly preview: Preview | null;
  readonly onSave: (value: TemplateDraft) => void;
  readonly onPreview: (
    locale: "ar" | "en",
    variables: Readonly<Record<string, string>>,
  ) => void;
  readonly onSend: (value: SendDraft) => void;
  readonly onRetry: (value: NotificationDispatch) => void;
  readonly onInspect: (value: NotificationDispatch) => void;
}) {
  const ar = p.locale === "ar";
  const title = ar ? "الإشعارات" : "Notifications";
  return (
    <section aria-labelledby="notifications-title">
      <PageMeta
        title={title}
        breadcrumbs={ar ? ["الرئيسية", "الإشعارات"] : ["Home", "Notifications"]}
      />
      <h1 id="notifications-title">{title}</h1>
      <nav aria-label={ar ? "أقسام الإشعارات" : "Notification sections"}>
        <Link to="/notifications/templates">
          {ar ? "القوالب" : "Templates"}
        </Link>
        {" · "}
        <Link to="/notifications/send">{ar ? "إرسال" : "Send"}</Link>
        {" · "}
        <Link to="/notifications/history">{ar ? "السجل" : "History"}</Link>
      </nav>
      {p.error ? <p role="alert">{p.error}</p> : null}
      {p.view === "templates" ? (
        <TemplateList {...p} />
      ) : p.view === "editor" ? (
        <TemplateForm key={p.selected?.id ?? "new"} {...p} />
      ) : p.view === "preview" ? (
        <PreviewPanel {...p} />
      ) : p.view === "send" ? (
        <SendForm {...p} />
      ) : p.view === "history" ? (
        <History {...p} />
      ) : (
        <TemplateDetail {...p} />
      )}
    </section>
  );
}

function TemplateList(p: Parameters<typeof NotificationsPage>[0]) {
  const ar = p.locale === "ar";
  return (
    <section aria-labelledby="template-list-title">
      <h2 id="template-list-title">
        {ar ? "قوالب الإشعارات" : "Notification templates"}
      </h2>
      <p>
        <Link to="/notifications/templates/new">
          {ar ? "إنشاء قالب" : "Create template"}
        </Link>
      </p>
      {p.templates.length === 0 ? (
        <p>{ar ? "لا توجد قوالب." : "No templates."}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{ar ? "الرمز" : "Code"}</th>
              <th>{ar ? "القناة" : "Channel"}</th>
              <th>{ar ? "الحالة" : "Status"}</th>
              <th>{ar ? "الإجراء" : "Action"}</th>
            </tr>
          </thead>
          <tbody>
            {p.templates.map((x) => (
              <tr key={x.id}>
                <td>
                  <bdi>{x.code}</bdi>
                </td>
                <td>{x.channel}</td>
                <td>{x.status}</td>
                <td>
                  <Link to={`/notifications/templates/${x.id}`}>
                    {ar ? "فتح" : "Open"}
                  </Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}

function TemplateDetail(p: Parameters<typeof NotificationsPage>[0]) {
  const x = p.selected;
  const ar = p.locale === "ar";
  if (!x)
    return (
      <p role="alert">{ar ? "القالب غير متاح." : "Template unavailable."}</p>
    );
  return (
    <article aria-labelledby="template-detail-title">
      <h2 id="template-detail-title">{ar ? x.titleAr : x.titleEn}</h2>
      <dl>
        <dt>{ar ? "الرمز" : "Code"}</dt>
        <dd>
          <bdi>{x.code}</bdi>
        </dd>
        <dt>{ar ? "القناة" : "Channel"}</dt>
        <dd>{x.channel}</dd>
        <dt>{ar ? "الحالة" : "Status"}</dt>
        <dd>{x.status}</dd>
        <dt>English</dt>
        <dd>
          {x.titleEn}
          <br />
          {x.bodyEn}
        </dd>
        <dt>العربية</dt>
        <dd dir="rtl">
          {x.titleAr}
          <br />
          {x.bodyAr}
        </dd>
      </dl>
      <p>
        <Link to={`/notifications/templates/${x.id}/edit`}>
          {ar ? "تعديل" : "Edit"}
        </Link>
        {" · "}
        <Link to={`/notifications/templates/${x.id}/preview`}>
          {ar ? "معاينة محمية" : "Protected preview"}
        </Link>
      </p>
    </article>
  );
}

function TemplateForm(p: Parameters<typeof NotificationsPage>[0]) {
  const x = p.selected;
  const ar = p.locale === "ar";
  const [draft, setDraft] = useState<TemplateDraft>(() => ({
    code: x?.code ?? "",
    titleEn: x?.titleEn ?? "",
    titleAr: x?.titleAr ?? "",
    bodyEn: x?.bodyEn ?? "",
    bodyAr: x?.bodyAr ?? "",
    channel: x?.channel ?? "EMAIL",
    status: x?.status ?? "ACTIVE",
  }));
  const submit = (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    p.onSave(draft);
  };
  return (
    <form onSubmit={submit} aria-labelledby="template-editor-title">
      <h2 id="template-editor-title">
        {x
          ? ar
            ? "تعديل القالب"
            : "Edit template"
          : ar
            ? "إنشاء قالب"
            : "Create template"}
      </h2>
      {!x ? (
        <label>
          {ar ? "الرمز" : "Code"}
          <input
            required
            pattern="[A-Za-z][A-Za-z0-9_]*"
            value={draft.code}
            onChange={(e) => {
              setDraft({ ...draft, code: e.target.value });
            }}
          />
        </label>
      ) : null}
      <label>
        English title
        <input
          required
          maxLength={255}
          value={draft.titleEn}
          onChange={(e) => {
            setDraft({ ...draft, titleEn: e.target.value });
          }}
        />
      </label>
      <label>
        العنوان العربي
        <input
          dir="rtl"
          required
          maxLength={255}
          value={draft.titleAr}
          onChange={(e) => {
            setDraft({ ...draft, titleAr: e.target.value });
          }}
        />
      </label>
      <label>
        English body
        <textarea
          required
          maxLength={10000}
          value={draft.bodyEn}
          onChange={(e) => {
            setDraft({ ...draft, bodyEn: e.target.value });
          }}
        />
      </label>
      <label>
        النص العربي
        <textarea
          dir="rtl"
          required
          maxLength={10000}
          value={draft.bodyAr}
          onChange={(e) => {
            setDraft({ ...draft, bodyAr: e.target.value });
          }}
        />
      </label>
      <label>
        {ar ? "القناة" : "Channel"}
        <select
          value={draft.channel}
          onChange={(e) => {
            setDraft({
              ...draft,
              channel: e.target.value as TemplateDraft["channel"],
            });
          }}
        >
          {["IN_APP", "EMAIL", "SMS", "WHATSAPP", "PUSH"].map((v) => (
            <option key={v}>{v}</option>
          ))}
        </select>
      </label>
      {x ? (
        <label>
          {ar ? "الحالة" : "Status"}
          <select
            value={draft.status}
            onChange={(e) => {
              setDraft({
                ...draft,
                status: e.target.value as NonNullable<TemplateDraft["status"]>,
              });
            }}
          >
            {["ACTIVE", "INACTIVE"].map((v) => (
              <option key={v}>{v}</option>
            ))}
          </select>
        </label>
      ) : null}
      <button disabled={p.busy} type="submit">
        {p.busy ? (ar ? "جارٍ الحفظ…" : "Saving…") : ar ? "حفظ" : "Save"}
      </button>
    </form>
  );
}

const parseVariables = (value: string) =>
  Object.fromEntries(
    value
      .split("\n")
      .map((line) => line.trim())
      .filter(Boolean)
      .map((line) => {
        const index = line.indexOf("=");
        return index < 1
          ? [line, ""]
          : [line.slice(0, index).trim(), line.slice(index + 1).trim()];
      }),
  );
function PreviewPanel(p: Parameters<typeof NotificationsPage>[0]) {
  const ar = p.locale === "ar";
  const [locale, setLocale] = useState<"ar" | "en">(p.locale);
  const [variables, setVariables] = useState("");
  if (!p.selected)
    return (
      <p role="alert">{ar ? "القالب غير متاح." : "Template unavailable."}</p>
    );
  return (
    <section aria-labelledby="preview-title">
      <h2 id="preview-title">{ar ? "معاينة القالب" : "Template preview"}</h2>
      <label>
        {ar ? "لغة العرض" : "Preview locale"}
        <select
          value={locale}
          onChange={(e) => {
            setLocale(e.target.value as "ar" | "en");
          }}
        >
          <option value="en">English</option>
          <option value="ar">العربية</option>
        </select>
      </label>
      <label>
        {ar ? "المتغيرات (مفتاح=قيمة)" : "Variables (key=value)"}
        <textarea
          value={variables}
          onChange={(e) => {
            setVariables(e.target.value);
          }}
        />
      </label>
      <button
        disabled={p.busy}
        onClick={() => {
          p.onPreview(locale, parseVariables(variables));
        }}
      >
        {ar ? "إنشاء المعاينة" : "Render preview"}
      </button>
      {p.preview ? (
        <article
          lang={p.preview.locale}
          dir={p.preview.locale === "ar" ? "rtl" : "ltr"}
        >
          <h3>{p.preview.title}</h3>
          <p>{p.preview.body}</p>
        </article>
      ) : null}
    </section>
  );
}

function SendForm(p: Parameters<typeof NotificationsPage>[0]) {
  const ar = p.locale === "ar";
  const active = p.templates.filter((x) => x.status === "ACTIVE");
  const [templateId, setTemplateId] = useState("");
  const [recipientUserId, setRecipient] = useState("");
  const [type, setType] = useState("SYSTEM");
  const [locale, setLocale] = useState<"ar" | "en">(p.locale);
  const [variables, setVariables] = useState("");
  const valid = templateId !== "" && recipientUserId !== "";
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        if (valid)
          p.onSend({
            templateId,
            recipientUserId,
            type,
            locale,
            variables: parseVariables(variables),
          });
      }}
      aria-labelledby="send-title"
    >
      <h2 id="send-title">{ar ? "إرسال إشعار" : "Send notification"}</h2>
      <label>
        {ar ? "القالب النشط" : "Active template"}
        <select
          required
          value={templateId}
          onChange={(e) => {
            setTemplateId(e.target.value);
          }}
        >
          <option value="">—</option>
          {active.map((x) => (
            <option key={x.id} value={x.id}>
              {x.code} · {x.channel}
            </option>
          ))}
        </select>
      </label>
      <label>
        {ar ? "المستلم" : "Recipient"}
        <select
          required
          value={recipientUserId}
          onChange={(e) => {
            setRecipient(e.target.value);
          }}
        >
          <option value="">—</option>
          {p.users
            .filter((x) => x.status === "ACTIVE")
            .map((x) => (
              <option key={x.id} value={x.id}>
                {x.displayName} · {x.maskedEmail ?? x.maskedPhone ?? x.userType}
              </option>
            ))}
        </select>
      </label>
      {p.users.length === 0 ? (
        <p role="note">
          {ar
            ? "يلزم إذن قراءة دليل المستخدمين لاختيار مستلم موثوق."
            : "User-directory read permission is required for an authoritative recipient selector."}
        </p>
      ) : null}
      <label>
        {ar ? "النوع" : "Type"}
        <select
          value={type}
          onChange={(e) => {
            setType(e.target.value);
          }}
        >
          {[
            "SYSTEM",
            "ORDER",
            "PAYMENT",
            "COMPLAINT",
            "SECURITY",
            "MARKETING",
          ].map((v) => (
            <option key={v}>{v}</option>
          ))}
        </select>
      </label>
      <label>
        {ar ? "اللغة" : "Locale"}
        <select
          value={locale}
          onChange={(e) => {
            setLocale(e.target.value as "ar" | "en");
          }}
        >
          <option value="en">English</option>
          <option value="ar">العربية</option>
        </select>
      </label>
      <label>
        {ar ? "المتغيرات (مفتاح=قيمة)" : "Variables (key=value)"}
        <textarea
          value={variables}
          onChange={(e) => {
            setVariables(e.target.value);
          }}
        />
      </label>
      <button disabled={p.busy || !valid} type="submit">
        {ar ? "مراجعة وإرسال" : "Review and send"}
      </button>
    </form>
  );
}

function History(p: Parameters<typeof NotificationsPage>[0]) {
  const ar = p.locale === "ar";
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const selected = useMemo(
    () => p.history.find((x) => x.id === selectedId) ?? null,
    [p.history, selectedId],
  );
  return (
    <section aria-labelledby="history-title">
      <h2 id="history-title">{ar ? "سجل الإرسال" : "Delivery history"}</h2>
      {p.history.length === 0 ? (
        <p>{ar ? "لا توجد عمليات إرسال." : "No notification deliveries."}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{ar ? "القالب" : "Template"}</th>
              <th>{ar ? "القناة/الحالة" : "Channel/status"}</th>
              <th>{ar ? "المحاولات" : "Attempts"}</th>
              <th>{ar ? "الوقت" : "Time"}</th>
              <th>{ar ? "الإجراء" : "Action"}</th>
            </tr>
          </thead>
          <tbody>
            {p.history.map((x) => (
              <tr key={x.id}>
                <td>
                  <bdi>{x.templateCode}</bdi>
                </td>
                <td>
                  {x.channel} · {x.status}
                </td>
                <td>{x.attemptCount}</td>
                <td>
                  <bdi>
                    {new Intl.DateTimeFormat(
                      p.locale === "ar" ? "ar-SA" : "en-SA",
                      {
                        dateStyle: "medium",
                        timeStyle: "short",
                        timeZone: "Asia/Riyadh",
                      },
                    ).format(new Date(x.createdAt))}
                  </bdi>
                </td>
                <td>
                  <button
                    onClick={() => {
                      setSelectedId(x.id);
                      p.onInspect(x);
                    }}
                  >
                    {ar ? "المحاولات" : "Attempts"}
                  </button>
                  {x.allowedActions.includes("RETRY") ? (
                    <button
                      disabled={p.busy}
                      onClick={() => {
                        p.onRetry(x);
                      }}
                    >
                      {ar ? "إعادة المحاولة" : "Retry"}
                    </button>
                  ) : null}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {selected ? (
        <AttemptList
          locale={p.locale}
          dispatch={selected}
          attempts={p.attempts}
        />
      ) : null}
    </section>
  );
}
function AttemptList({
  locale,
  dispatch,
  attempts,
}: {
  readonly locale: "ar" | "en";
  readonly dispatch: NotificationDispatch;
  readonly attempts: readonly DeliveryAttempt[];
}) {
  const ar = locale === "ar";
  return (
    <article aria-labelledby="attempts-title">
      <h3 id="attempts-title">
        {ar ? "محاولات التسليم" : "Delivery attempts"} ·{" "}
        <bdi>{dispatch.id}</bdi>
      </h3>
      {attempts.length === 0 ? (
        <p>
          {ar
            ? "اختر السجل مرة أخرى بعد تحميل المحاولات."
            : "Select the history row again after attempts load."}
        </p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>#</th>
              <th>{ar ? "القناة" : "Channel"}</th>
              <th>{ar ? "المزود" : "Provider"}</th>
              <th>{ar ? "الوجهة" : "Destination"}</th>
              <th>{ar ? "الحالة" : "Status"}</th>
              <th>{ar ? "الخطأ" : "Error"}</th>
            </tr>
          </thead>
          <tbody>
            {attempts.map((x) => (
              <tr key={x.id}>
                <td>{x.attemptNumber}</td>
                <td>{x.channel}</td>
                <td>{x.provider}</td>
                <td>
                  <bdi>{x.destinationMasked ?? "—"}</bdi>
                </td>
                <td>{x.status}</td>
                <td>{x.lastError ?? "—"}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </article>
  );
}
