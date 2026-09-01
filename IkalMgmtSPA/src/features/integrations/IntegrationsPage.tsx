import { useState, type SyntheticEvent } from "react";
import { Link } from "react-router-dom";
import type { BrandOptionViewModel } from "@features/brand-selector/model";
import type { LegalEntityOptionViewModel } from "@features/legal-entity-selector/model";
import { PageMeta } from "@shared/ui/PageMeta";
import type { AccountDraft, FaultDraft } from "./api";
import type {
  Account,
  Health,
  InboxDetail,
  InboxEvent,
  OutboxDetail,
  OutboxEvent,
  Provider,
} from "./model";
export type IntegrationsView =
  | "providers"
  | "accounts"
  | "account-editor"
  | "health"
  | "outbox"
  | "outbox-detail"
  | "inbox"
  | "inbox-detail"
  | "faults";
export function IntegrationsPage(p: {
  readonly locale: "ar" | "en";
  readonly view: IntegrationsView;
  readonly providers: readonly Provider[];
  readonly accounts: readonly Account[];
  readonly health: Health;
  readonly outbox: readonly OutboxEvent[];
  readonly inbox: readonly InboxEvent[];
  readonly outboxDetail: OutboxDetail | null;
  readonly inboxDetail: InboxDetail | null;
  readonly selectedAccount: Account | null;
  readonly legalEntities: readonly LegalEntityOptionViewModel[];
  readonly brands: readonly BrandOptionViewModel[];
  readonly mayManage: boolean;
  readonly mayViewRaw: boolean;
  readonly maySimulate: boolean;
  readonly busy: boolean;
  readonly error: string | null;
  readonly onSave: (v: AccountDraft) => void;
  readonly onRetry: (v: OutboxEvent) => void;
  readonly onDeadLetter: (v: OutboxEvent) => void;
  readonly onFault: (v: FaultDraft) => void;
  readonly onClearFaults: (provider?: string) => void;
  readonly onRunOutbox: () => void;
}) {
  const ar = p.locale === "ar",
    title = ar ? "التكاملات" : "Integrations";
  return (
    <section aria-labelledby="integrations-title">
      <PageMeta
        title={title}
        breadcrumbs={ar ? ["الرئيسية", "التكاملات"] : ["Home", "Integrations"]}
      />
      <h1 id="integrations-title">{title}</h1>
      <nav aria-label={ar ? "أقسام التكاملات" : "Integration sections"}>
        <Link to="/integrations/accounts">{ar ? "الحسابات" : "Accounts"}</Link>
        {" · "}
        <Link to="/integrations/providers">
          {ar ? "المزودون" : "Providers"}
        </Link>
        {" · "}
        <Link to="/integrations/health">{ar ? "الصحة" : "Health"}</Link>
        {" · "}
        <Link to="/integrations/outbox">Outbox</Link>
        {" · "}
        <Link to="/integrations/inbox">Inbox</Link>
        {p.maySimulate ? (
          <>
            {" "}
            {" · "}
            <Link to="/integrations/faults">
              {ar ? "محاكاة الأعطال" : "Fault controls"}
            </Link>
          </>
        ) : null}
      </nav>
      {p.error ? <p role="alert">{p.error}</p> : null}
      {p.view === "providers" ? (
        <Providers {...p} />
      ) : p.view === "accounts" ? (
        <Accounts {...p} />
      ) : p.view === "account-editor" ? (
        <AccountEditor key={p.selectedAccount?.id ?? "new"} {...p} />
      ) : p.view === "health" ? (
        <HealthPanel {...p} />
      ) : p.view === "outbox" ? (
        <OutboxList {...p} />
      ) : p.view === "outbox-detail" ? (
        <OutboxDetails {...p} />
      ) : p.view === "inbox" ? (
        <InboxList {...p} />
      ) : p.view === "inbox-detail" ? (
        <InboxDetails {...p} />
      ) : (
        <Faults {...p} />
      )}
    </section>
  );
}
type Props = Parameters<typeof IntegrationsPage>[0];
function Providers(p: Props) {
  const ar = p.locale === "ar";
  return (
    <section aria-labelledby="providers-title">
      <h2 id="providers-title">
        {ar ? "مزودو التكامل" : "Integration providers"}
      </h2>
      {p.providers.length === 0 ? (
        <p>{ar ? "لا يوجد مزودون." : "No providers."}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{ar ? "الرمز" : "Code"}</th>
              <th>{ar ? "الاسم" : "Name"}</th>
              <th>{ar ? "النوع" : "Type"}</th>
              <th>{ar ? "الحالة" : "Status"}</th>
            </tr>
          </thead>
          <tbody>
            {p.providers.map((value) => (
              <tr key={value.id}>
                <td>
                  <bdi>{value.code}</bdi>
                </td>
                <td>{ar ? value.nameAr : value.nameEn}</td>
                <td>{value.type}</td>
                <td>{value.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
const providerName = (p: Props, id: string) => {
  const v = p.providers.find((x) => x.id === id);
  return v ? (p.locale === "ar" ? v.nameAr : v.nameEn) : id;
};
function Accounts(p: Props) {
  const ar = p.locale === "ar";
  return (
    <section aria-labelledby="accounts-title">
      <h2 id="accounts-title">
        {ar ? "حسابات المزودين" : "Provider accounts"}
      </h2>
      {p.mayManage ? (
        <p>
          <Link to="/integrations/accounts/new">
            {ar ? "إضافة حساب" : "Add account"}
          </Link>
        </p>
      ) : null}
      {p.accounts.length === 0 ? (
        <p>{ar ? "لا توجد حسابات." : "No accounts."}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{ar ? "المزود" : "Provider"}</th>
              <th>{ar ? "الاسم" : "Name"}</th>
              <th>{ar ? "النطاق" : "Scope"}</th>
              <th>{ar ? "بيانات الاعتماد" : "Credentials"}</th>
              <th>{ar ? "الحالة" : "Status"}</th>
              <th>{ar ? "الإجراء" : "Action"}</th>
            </tr>
          </thead>
          <tbody>
            {p.accounts.map((x) => (
              <tr key={x.id}>
                <td>{providerName(p, x.providerId)}</td>
                <td>
                  {x.displayName}
                  <br />
                  <bdi>{x.externalAccountId}</bdi>
                </td>
                <td>
                  <bdi>{x.brandId ?? x.legalEntityId ?? "Company"}</bdi>
                </td>
                <td>
                  {x.credentialConfigured
                    ? ar
                      ? "مهيأة"
                      : "Configured"
                    : ar
                      ? "غير مهيأة"
                      : "Missing"}
                </td>
                <td>{x.status}</td>
                <td>
                  {p.mayManage ? (
                    <Link to={`/integrations/accounts/${x.id}/edit`}>
                      {ar ? "تعديل" : "Edit"}
                    </Link>
                  ) : (
                    "—"
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
function AccountEditor(p: Props) {
  const ar = p.locale === "ar",
    x = p.selectedAccount;
  const [draft, setDraft] = useState<AccountDraft>(() => ({
    providerId: x?.providerId ?? "",
    legalEntityId: x?.legalEntityId ?? null,
    brandId: x?.brandId ?? null,
    externalAccountId: x?.externalAccountId ?? "",
    displayName: x?.displayName ?? "",
    credentialSecretRef: null,
    status: x?.status ?? "INACTIVE",
  }));
  const submit = (e: SyntheticEvent<HTMLFormElement>) => {
    e.preventDefault();
    p.onSave(draft);
  };
  return (
    <form onSubmit={submit} aria-labelledby="account-editor-title">
      <h2 id="account-editor-title">
        {x
          ? ar
            ? "تعديل حساب"
            : "Edit account"
          : ar
            ? "إضافة حساب"
            : "Add account"}
      </h2>
      <p>
        {ar
          ? "لا تُعرض الأسرار أو تُخزّن في الواجهة. أدخل مرجع مخزن أسرار فقط."
          : "Secrets are never displayed or stored in the UI. Enter only a secret-store reference."}
      </p>
      {!x ? (
        <>
          <label>
            {ar ? "المزود" : "Provider"}
            <select
              required
              value={draft.providerId}
              onChange={(e) => {
                setDraft({ ...draft, providerId: e.target.value });
              }}
            >
              <option value="">—</option>
              {p.providers
                .filter((v) => v.status === "ACTIVE")
                .map((v) => (
                  <option key={v.id} value={v.id}>
                    {ar ? v.nameAr : v.nameEn}
                  </option>
                ))}
            </select>
          </label>
          <label>
            {ar ? "معرف الحساب الخارجي" : "External account ID"}
            <input
              required
              value={draft.externalAccountId}
              onChange={(e) => {
                setDraft({ ...draft, externalAccountId: e.target.value });
              }}
            />
          </label>
        </>
      ) : null}
      <label>
        {ar ? "اسم العرض" : "Display name"}
        <input
          required
          value={draft.displayName}
          onChange={(e) => {
            setDraft({ ...draft, displayName: e.target.value });
          }}
        />
      </label>
      <label>
        {ar ? "الكيان القانوني" : "Legal entity"}
        <select
          value={draft.legalEntityId ?? ""}
          onChange={(e) => {
            setDraft({
              ...draft,
              legalEntityId: e.target.value || null,
              brandId: null,
            });
          }}
        >
          <option value="">{ar ? "نطاق الشركة" : "Company scope"}</option>
          {p.legalEntities.map((v) => (
            <option key={v.id} value={v.id}>
              {v.name[p.locale]}
            </option>
          ))}
        </select>
      </label>
      <label>
        {ar ? "العلامة" : "Brand"}
        <select
          value={draft.brandId ?? ""}
          onChange={(e) => {
            setDraft({ ...draft, brandId: e.target.value || null });
          }}
        >
          <option value="">—</option>
          {p.brands
            .filter(
              (v) =>
                !draft.legalEntityId || v.legalEntityId === draft.legalEntityId,
            )
            .map((v) => (
              <option key={v.id} value={v.id}>
                {v.name[p.locale]}
              </option>
            ))}
        </select>
      </label>
      <label>
        {x
          ? ar
            ? "مرجع اعتماد جديد (اختياري)"
            : "New credential reference (optional)"
          : ar
            ? "مرجع الاعتماد"
            : "Credential reference"}
        <input
          type="password"
          autoComplete="off"
          spellCheck={false}
          required={!x}
          placeholder="secret://provider/account"
          value={draft.credentialSecretRef ?? ""}
          onChange={(e) => {
            setDraft({ ...draft, credentialSecretRef: e.target.value || null });
          }}
        />
      </label>
      <label>
        {ar ? "الحالة" : "Status"}
        <select
          value={draft.status}
          onChange={(e) => {
            setDraft({
              ...draft,
              status: e.target.value as AccountDraft["status"],
            });
          }}
        >
          {["ACTIVE", "INACTIVE", "ERROR"].map((v) => (
            <option key={v}>{v}</option>
          ))}
        </select>
      </label>
      <button disabled={p.busy}>{ar ? "حفظ" : "Save"}</button>
    </form>
  );
}
function HealthPanel(p: Props) {
  const ar = p.locale === "ar",
    h = p.health;
  return (
    <section aria-labelledby="health-title">
      <h2 id="health-title">{ar ? "صحة المزودين" : "Provider health"}</h2>
      <p role="status">
        {h.status} · <bdi>{h.environment}</bdi>
      </p>
      <p>
        {ar ? "فشل Outbox" : "Failed outbox"}: {h.failedOutboxEvents} ·{" "}
        {ar ? "رسائل ميتة" : "Dead letter"}: {h.deadLetterEvents} ·{" "}
        {ar ? "فشل Inbox" : "Failed inbox"}: {h.failedInboxEvents}
      </p>
      <table>
        <thead>
          <tr>
            <th>{ar ? "المزود" : "Provider"}</th>
            <th>{ar ? "الحالة" : "Status"}</th>
            <th>{ar ? "الحسابات النشطة" : "Active accounts"}</th>
            <th>{ar ? "حسابات الخطأ" : "Error accounts"}</th>
          </tr>
        </thead>
        <tbody>
          {h.providers.map((x) => (
            <tr key={x.providerId}>
              <td>
                <bdi>{x.code}</bdi>
              </td>
              <td>{x.status}</td>
              <td>{x.activeAccounts}</td>
              <td>{x.errorAccounts}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
function OutboxList(p: Props) {
  const ar = p.locale === "ar";
  return (
    <section aria-labelledby="outbox-title">
      <h2 id="outbox-title">Outbox</h2>
      {p.outbox.length === 0 ? (
        <p>{ar ? "لا توجد أحداث." : "No events."}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{ar ? "الحدث" : "Event"}</th>
              <th>{ar ? "الحالة" : "Status"}</th>
              <th>{ar ? "المحاولات" : "Attempts"}</th>
              <th>{ar ? "الإجراء" : "Action"}</th>
            </tr>
          </thead>
          <tbody>
            {p.outbox.map((x) => (
              <tr key={x.id}>
                <td>
                  <bdi>{x.eventType}</bdi>
                  <br />
                  <bdi>
                    {x.aggregateType}:{x.aggregateId}
                  </bdi>
                </td>
                <td>{x.status}</td>
                <td>{x.attemptCount}</td>
                <td>
                  <Link to={`/integrations/outbox/${x.id}`}>
                    {ar ? "تفاصيل" : "Detail"}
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
function OutboxDetails(p: Props) {
  const ar = p.locale === "ar",
    d = p.outboxDetail;
  if (!d)
    return <p role="alert">{ar ? "الحدث غير متاح." : "Event unavailable."}</p>;
  const x = d.event;
  return (
    <article aria-labelledby="outbox-detail-title">
      <h2 id="outbox-detail-title">
        Outbox · <bdi>{x.eventType}</bdi>
      </h2>
      <dl>
        <dt>ID</dt>
        <dd>
          <bdi>{x.id}</bdi>
        </dd>
        <dt>{ar ? "الحالة" : "Status"}</dt>
        <dd>{x.status}</dd>
        <dt>{ar ? "المحاولات" : "Attempts"}</dt>
        <dd>{x.attemptCount}</dd>
        <dt>{ar ? "آخر خطأ" : "Last error"}</dt>
        <dd>{x.lastError ?? "—"}</dd>
        <dt>{ar ? "سبب الرسالة الميتة" : "Dead-letter reason"}</dt>
        <dd>{d.deadLetterReason ?? "—"}</dd>
      </dl>
      {d.rawPayloadAuthorized && d.payloadJson ? (
        <section aria-labelledby="payload-title">
          <h3 id="payload-title">
            {ar ? "الحمولة الخام المقيدة" : "Restricted raw payload"}
          </h3>
          <pre>
            <code>{d.payloadJson}</code>
          </pre>
        </section>
      ) : (
        <p>
          {d.rawPayloadAvailable
            ? ar
              ? "الحمولة موجودة لكن عرضها يتطلب إذن integration.payload.raw.read."
              : "Payload exists, but viewing it requires integration.payload.raw.read."
            : ar
              ? "لا توجد حمولة محفوظة."
              : "No payload retained."}
        </p>
      )}
      {p.mayManage && x.allowedActions.includes("RETRY") ? (
        <button
          disabled={p.busy}
          onClick={() => {
            p.onRetry(x);
          }}
        >
          {ar ? "إعادة المحاولة" : "Retry"}
        </button>
      ) : null}
      {p.mayManage && x.allowedActions.includes("DEAD_LETTER") ? (
        <button
          disabled={p.busy}
          onClick={() => {
            p.onDeadLetter(x);
          }}
        >
          {ar ? "نقل إلى الرسائل الميتة" : "Dead-letter"}
        </button>
      ) : null}
    </article>
  );
}
function InboxList(p: Props) {
  const ar = p.locale === "ar";
  return (
    <section aria-labelledby="inbox-title">
      <h2 id="inbox-title">Inbox</h2>
      {p.inbox.length === 0 ? (
        <p>{ar ? "لا توجد أحداث." : "No events."}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{ar ? "المزود" : "Provider"}</th>
              <th>{ar ? "معرف الحدث الخارجي" : "External event ID"}</th>
              <th>{ar ? "الحالة" : "Status"}</th>
              <th>{ar ? "الإجراء" : "Action"}</th>
            </tr>
          </thead>
          <tbody>
            {p.inbox.map((x) => (
              <tr key={x.id}>
                <td>
                  <bdi>{x.provider}</bdi>
                </td>
                <td>
                  <bdi>{x.externalEventId}</bdi>
                </td>
                <td>{x.status}</td>
                <td>
                  <Link to={`/integrations/inbox/${x.id}`}>
                    {ar ? "تفاصيل" : "Detail"}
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
function InboxDetails(p: Props) {
  const ar = p.locale === "ar",
    d = p.inboxDetail;
  if (!d)
    return <p role="alert">{ar ? "الحدث غير متاح." : "Event unavailable."}</p>;
  return (
    <article aria-labelledby="inbox-detail-title">
      <h2 id="inbox-detail-title">
        Inbox · <bdi>{d.event.provider}</bdi>
      </h2>
      <dl>
        <dt>{ar ? "المعرف الخارجي" : "External ID"}</dt>
        <dd>
          <bdi>{d.event.externalEventId}</bdi>
        </dd>
        <dt>{ar ? "الحالة" : "Status"}</dt>
        <dd>{d.event.status}</dd>
        <dt>SHA-256</dt>
        <dd>
          <bdi>{d.payloadHash}</bdi>
        </dd>
        <dt>{ar ? "الحمولة الخام محفوظة" : "Raw payload retained"}</dt>
        <dd>
          {d.rawPayloadRetained ? (ar ? "نعم" : "Yes") : ar ? "لا" : "No"}
        </dd>
      </dl>
      <p>
        {ar
          ? "يُستخدم معرف الحدث والتجزئة لمنع التأثيرات المكررة عند إعادة الإرسال."
          : "The external event ID and payload hash prevent duplicate effects during replay."}
      </p>
    </article>
  );
}
function Faults(p: Props) {
  const ar = p.locale === "ar";
  const [provider, setProvider] = useState("all"),
    [operation, setOperation] = useState(""),
    [mode, setMode] = useState<FaultDraft["mode"]>("FAIL"),
    [remaining, setRemaining] = useState("1"),
    [reason, setReason] = useState("");
  if (!p.maySimulate)
    return (
      <p role="alert">
        {ar
          ? "هذه الأدوات لمشرف التطوير فقط."
          : "These controls are restricted to development super administrators."}
      </p>
    );
  return (
    <section aria-labelledby="faults-title">
      <h2 id="faults-title">
        {ar ? "محاكاة أعطال المزود" : "Provider fault simulation"}
      </h2>
      <p role="note">
        {ar
          ? "لبيئات التطوير المحلية فقط. لا تُعرض بيانات اعتماد."
          : "Local development only. Credentials are never exposed."}
      </p>
      <form
        onSubmit={(e) => {
          e.preventDefault();
          p.onFault({
            provider,
            ...(operation === "" ? {} : { operation }),
            mode,
            remainingCalls: Number(remaining),
            reason,
          });
        }}
      >
        <label>
          {ar ? "المزود" : "Provider"}
          <input
            required
            value={provider}
            onChange={(e) => {
              setProvider(e.target.value);
            }}
          />
        </label>
        <label>
          {ar ? "العملية (اختياري)" : "Operation (optional)"}
          <input
            value={operation}
            onChange={(e) => {
              setOperation(e.target.value);
            }}
          />
        </label>
        <label>
          {ar ? "النمط" : "Mode"}
          <select
            value={mode}
            onChange={(e) => {
              setMode(e.target.value as FaultDraft["mode"]);
            }}
          >
            {["FAIL", "TIMEOUT", "DEAD_LETTER"].map((v) => (
              <option key={v}>{v}</option>
            ))}
          </select>
        </label>
        <label>
          {ar ? "عدد الاستدعاءات" : "Remaining calls"}
          <input
            type="number"
            min="1"
            value={remaining}
            onChange={(e) => {
              setRemaining(e.target.value);
            }}
          />
        </label>
        <label>
          {ar ? "السبب" : "Reason"}
          <textarea
            required
            maxLength={200}
            value={reason}
            onChange={(e) => {
              setReason(e.target.value);
            }}
          />
        </label>
        <button disabled={p.busy}>
          {ar ? "تفعيل العطل" : "Activate fault"}
        </button>
      </form>
      <button
        disabled={p.busy}
        onClick={() => {
          p.onRunOutbox();
        }}
      >
        {ar ? "تشغيل Outbox" : "Run outbox"}
      </button>
      <button
        disabled={p.busy}
        onClick={() => {
          p.onClearFaults(provider === "all" ? undefined : provider);
        }}
      >
        {ar ? "مسح الأعطال" : "Clear faults"}
      </button>
    </section>
  );
}
