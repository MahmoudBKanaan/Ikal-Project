import { useState, type ReactNode } from "react";
import { SpaLink } from "@shared/ui/SpaLink";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import type { TaxWorkspace, VatReport, ZatcaSubmission } from "./model";
import type { TaxCodeDraft, ProfileDraft, ReportDraft } from "./api";

export type TaxView =
  "codes" | "profiles" | "reports" | "invoices" | "submission";

interface Props {
  readonly locale: "ar" | "en";
  readonly view: TaxView;
  readonly workspace: TaxWorkspace;
  readonly legalEntityId: string;
  readonly busy: boolean;
  readonly error: string | null;
  readonly currentSubmission: ZatcaSubmission | null;
  readonly onSaveCode: (id: string | null, value: TaxCodeDraft) => void;
  readonly onSaveProfile: (id: string, value: ProfileDraft) => void;
  readonly onGenerate: (value: ReportDraft) => void;
  readonly onFinalize: (value: VatReport) => void;
  readonly onValidate: (id: string) => void;
  readonly onSubmit: (id: string) => void;
  readonly onOutcome: (id: string, outcome: string) => void;
  readonly onRetry: (id: string) => void;
}

const money = (value: string, locale: "ar" | "en") =>
  formatCurrencyAmount(value, "SAR", locale);

const copy = (ar: boolean, arabic: string, english: string) =>
  ar ? arabic : english;

const navigation: readonly {
  readonly view: Exclude<TaxView, "submission">;
  readonly href: string;
  readonly icon: string;
  readonly en: string;
  readonly ar: string;
}[] = [
  {
    view: "invoices",
    href: "/finance/tax/invoices",
    icon: "▤",
    en: "Tax invoices",
    ar: "الفواتير الضريبية",
  },
  {
    view: "codes",
    href: "/finance/tax/codes",
    icon: "%",
    en: "Tax codes",
    ar: "الرموز الضريبية",
  },
  {
    view: "profiles",
    href: "/finance/tax/profiles",
    icon: "◇",
    en: "ZATCA profile",
    ar: "ملف هيئة الزكاة",
  },
  {
    view: "reports",
    href: "/finance/tax/reports",
    icon: "▥",
    en: "VAT reports",
    ar: "تقارير الضريبة",
  },
] as const;

export function TaxSimulatorPage(props: Props) {
  const ar = props.locale === "ar";
  return (
    <section className={`compliance-page compliance-page--${props.view}`}>
      <header className="compliance-hero">
        <div className="compliance-hero__copy">
          <span className="compliance-eyebrow">
            {copy(ar, "الإدارة المالية", "Finance management")}
          </span>
          <h1>
            {copy(
              ar,
              "مركز محاكاة الامتثال الضريبي",
              "Tax compliance simulation center",
            )}
          </h1>
          <p>
            {copy(
              ar,
              "مساحة موحّدة لمراجعة الفواتير والرموز الضريبية وتقارير ضريبة القيمة المضافة وعمليات المحاكاة مع هيئة الزكاة والضريبة والجمارك.",
              "A unified workspace for invoices, tax codes, VAT reports, and simulated ZATCA submission workflows.",
            )}
          </p>
        </div>
        <div className="compliance-hero__environment" role="status">
          <span aria-hidden="true" className="compliance-hero__shield">
            ✓
          </span>
          <div>
            <strong>{copy(ar, "بيئة آمنة", "Safe environment")}</strong>
            <span>{copy(ar, "محاكاة تطويرية", "Development simulation")}</span>
          </div>
        </div>
      </header>

      <section
        aria-label={copy(ar, "ملخص الامتثال", "Compliance summary")}
        className="compliance-metrics"
      >
        <Metric
          accent="primary"
          icon="▤"
          label={copy(ar, "الفواتير", "Invoices")}
          value={props.workspace.invoices.length}
        />
        <Metric
          accent="tertiary"
          icon="%"
          label={copy(ar, "الرموز الضريبية", "Tax codes")}
          value={props.workspace.taxCodes.length}
        />
        <Metric
          accent="secondary"
          icon="▥"
          label={copy(ar, "تقارير الضريبة", "VAT reports")}
          value={props.workspace.reports.length}
        />
        <Metric
          accent="warm"
          icon="◇"
          label={copy(ar, "ملفات الهيئة", "ZATCA profiles")}
          value={props.workspace.profiles.length}
        />
      </section>

      <aside className="compliance-notice" role="note">
        <span aria-hidden="true" className="compliance-notice__icon">
          i
        </span>
        <div>
          <strong>{copy(ar, "للتطوير فقط", "Development only")}</strong>
          <p>
            {copy(
              ar,
              "هذه المساحة لا تنشئ إقراراً ضريبياً قانونياً ولا تمنح اعتماد امتثال إنتاجي، ولا ترسل أي بيانات إلى الهيئة.",
              "This workspace does not create a statutory VAT filing or production compliance certification, and sends no data to ZATCA.",
            )}
          </p>
        </div>
      </aside>

      <nav
        aria-label={copy(
          ar,
          "أقسام الامتثال الضريبي",
          "Tax compliance sections",
        )}
        className="compliance-navigation"
      >
        {navigation.map((item) => {
          const selected =
            props.view === item.view ||
            (props.view === "submission" && item.view === "invoices");
          return (
            <SpaLink
              aria-current={selected ? "page" : undefined}
              className={selected ? "is-active" : undefined}
              href={item.href}
              key={item.view}
            >
              <span aria-hidden="true">{item.icon}</span>
              {ar ? item.ar : item.en}
            </SpaLink>
          );
        })}
      </nav>

      {props.error === null ? null : (
        <div className="compliance-alert" role="alert">
          <span aria-hidden="true">!</span>
          <p>{props.error}</p>
        </div>
      )}

      <div className="compliance-content">
        {props.view === "codes" ? (
          <Codes {...props} />
        ) : props.view === "profiles" ? (
          <Profiles {...props} />
        ) : props.view === "reports" ? (
          <Reports {...props} />
        ) : props.view === "submission" ? (
          <Submission {...props} detail />
        ) : (
          <Invoices {...props} />
        )}
      </div>
    </section>
  );
}

function Metric({
  accent,
  icon,
  label,
  value,
}: {
  readonly accent: "primary" | "secondary" | "tertiary" | "warm";
  readonly icon: string;
  readonly label: string;
  readonly value: number;
}) {
  return (
    <article className={`compliance-metric compliance-metric--${accent}`}>
      <span aria-hidden="true" className="compliance-metric__icon">
        {icon}
      </span>
      <div>
        <strong>{value}</strong>
        <span>{label}</span>
      </div>
    </article>
  );
}

function SectionHeading({
  ar,
  icon,
  titleAr,
  titleEn,
  descriptionAr,
  descriptionEn,
}: {
  readonly ar: boolean;
  readonly icon: string;
  readonly titleAr: string;
  readonly titleEn: string;
  readonly descriptionAr: string;
  readonly descriptionEn: string;
}) {
  return (
    <header className="compliance-section-heading">
      <span aria-hidden="true" className="compliance-section-heading__icon">
        {icon}
      </span>
      <div>
        <h2>{copy(ar, titleAr, titleEn)}</h2>
        <p>{copy(ar, descriptionAr, descriptionEn)}</p>
      </div>
    </header>
  );
}

function StatusChip({ value }: { readonly value: string }) {
  return (
    <span
      className={`compliance-status compliance-status--${statusTone(value)}`}
    >
      <span aria-hidden="true" />
      {humanize(value)}
    </span>
  );
}

function Codes(props: Props) {
  const ar = props.locale === "ar";
  const [editing, setEditing] = useState<string | null>(null);
  const initialDraft = (): TaxCodeDraft => ({
    legalEntityId: props.legalEntityId,
    code: "",
    rate: "0.150000",
    taxType: "VAT",
    category: "S",
    validFrom: new Date().toISOString().slice(0, 10),
    validTo: null,
    status: "ACTIVE",
  });
  const [draft, setDraft] = useState<TaxCodeDraft>(initialDraft);
  const edit = (id: string) => {
    const selected = props.workspace.taxCodes.find((code) => code.id === id);
    if (selected) {
      setEditing(id);
      setDraft({ ...selected });
    }
  };
  const cancel = () => {
    setEditing(null);
    setDraft(initialDraft());
  };
  return (
    <section className="compliance-section">
      <SectionHeading
        ar={ar}
        descriptionAr="عرّف نسب وفئات الضريبة وفترات سريانها لكل كيان قانوني."
        descriptionEn="Configure tax rates, categories, and effective periods for this legal entity."
        icon="%"
        titleAr="الرموز الضريبية"
        titleEn="Tax codes"
      />
      <div className="compliance-split-layout">
        <article className="compliance-panel compliance-panel--table">
          <PanelHeading
            ar={ar}
            count={props.workspace.taxCodes.length}
            eyebrowAr="الدليل"
            eyebrowEn="Directory"
            titleAr="الرموز الحالية"
            titleEn="Current tax codes"
          />
          <div className="compliance-table-scroll">
            <table className="compliance-table">
              <thead>
                <tr>
                  <th>{copy(ar, "الرمز", "Code")}</th>
                  <th>{copy(ar, "النسبة", "Rate")}</th>
                  <th>{copy(ar, "النوع", "Type")}</th>
                  <th>{copy(ar, "السريان", "Validity")}</th>
                  <th>{copy(ar, "الحالة", "Status")}</th>
                  <th>{copy(ar, "الإجراء", "Action")}</th>
                </tr>
              </thead>
              <tbody>
                {props.workspace.taxCodes.map((taxCode) => (
                  <tr key={taxCode.id}>
                    <td>
                      <strong>{taxCode.code}</strong>
                    </td>
                    <td>{formatRate(taxCode.rate, props.locale)}</td>
                    <td>
                      {taxCode.taxType} · {taxCode.category}
                    </td>
                    <td>
                      <time dateTime={taxCode.validFrom}>
                        {taxCode.validFrom}
                      </time>
                      <span className="compliance-table__secondary">
                        {taxCode.validTo ?? copy(ar, "مفتوح", "Open ended")}
                      </span>
                    </td>
                    <td>
                      <StatusChip value={taxCode.status} />
                    </td>
                    <td>
                      <button
                        className="compliance-button compliance-button--tonal"
                        onClick={() => {
                          edit(taxCode.id);
                        }}
                        type="button"
                      >
                        {copy(ar, "تعديل", "Edit")}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {props.workspace.taxCodes.length === 0 ? (
            <EmptyState
              ar={ar}
              textAr="لم تتم إضافة رموز ضريبية بعد."
              textEn="No tax codes have been added yet."
            />
          ) : null}
        </article>

        <article className="compliance-panel compliance-panel--editor">
          <PanelHeading
            ar={ar}
            eyebrowAr="المحرر"
            eyebrowEn="Editor"
            titleAr={editing ? "تحديث الرمز الضريبي" : "رمز ضريبي جديد"}
            titleEn={editing ? "Update tax code" : "Create tax code"}
          />
          <form
            className="compliance-form compliance-form--two-column"
            onSubmit={(event) => {
              event.preventDefault();
              props.onSaveCode(editing, draft);
            }}
          >
            <Field label={copy(ar, "الرمز", "Code")}>
              <input
                disabled={editing !== null}
                onChange={(event) => {
                  setDraft({ ...draft, code: event.target.value });
                }}
                placeholder="VAT15"
                required
                value={draft.code}
              />
            </Field>
            <Field label={copy(ar, "النسبة العشرية", "Decimal rate")}>
              <input
                inputMode="decimal"
                onChange={(event) => {
                  setDraft({ ...draft, rate: event.target.value });
                }}
                placeholder="0.150000"
                required
                value={draft.rate}
              />
            </Field>
            <Field label={copy(ar, "نوع الضريبة", "Tax type")}>
              <select
                onChange={(event) => {
                  setDraft({ ...draft, taxType: event.target.value });
                }}
                value={draft.taxType}
              >
                {["VAT", "EXEMPT", "ZERO_RATED", "OUT_OF_SCOPE"].map(
                  (value) => (
                    <option key={value}>{value}</option>
                  ),
                )}
              </select>
            </Field>
            <Field label={copy(ar, "الفئة", "Category")}>
              <select
                onChange={(event) => {
                  setDraft({ ...draft, category: event.target.value });
                }}
                value={draft.category}
              >
                {["S", "Z", "E", "O"].map((value) => (
                  <option key={value}>{value}</option>
                ))}
              </select>
            </Field>
            <Field label={copy(ar, "ساري من", "Valid from")}>
              <input
                onChange={(event) => {
                  setDraft({ ...draft, validFrom: event.target.value });
                }}
                required
                type="date"
                value={draft.validFrom}
              />
            </Field>
            <Field label={copy(ar, "ساري إلى", "Valid to")}>
              <input
                onChange={(event) => {
                  setDraft({ ...draft, validTo: event.target.value || null });
                }}
                type="date"
                value={draft.validTo ?? ""}
              />
            </Field>
            <Field label={copy(ar, "الحالة", "Status")}>
              <select
                onChange={(event) => {
                  setDraft({ ...draft, status: event.target.value });
                }}
                value={draft.status}
              >
                <option>ACTIVE</option>
                <option>INACTIVE</option>
              </select>
            </Field>
            <div className="compliance-form__actions">
              <button
                className="compliance-button"
                disabled={props.busy}
                type="submit"
              >
                {editing
                  ? copy(ar, "حفظ التحديث", "Save update")
                  : copy(ar, "إنشاء الرمز", "Create code")}
              </button>
              {editing ? (
                <button
                  className="compliance-button compliance-button--text"
                  onClick={cancel}
                  type="button"
                >
                  {copy(ar, "إلغاء", "Cancel")}
                </button>
              ) : null}
            </div>
          </form>
        </article>
      </div>
    </section>
  );
}

function Profiles(props: Props) {
  const ar = props.locale === "ar";
  const profile = props.workspace.profiles[0];
  const [draft, setDraft] = useState<ProfileDraft>({
    environment: profile?.environment ?? "SIMULATION",
    status: profile?.status ?? "ACTIVE",
    simulation: true,
    clearanceEnabled: profile?.clearanceEnabled ?? true,
    reportingEnabled: profile?.reportingEnabled ?? true,
  });
  return (
    <section className="compliance-section">
      <SectionHeading
        ar={ar}
        descriptionAr="راجع إعدادات الربط غير السرية وحالة واجهات التخليص والإبلاغ."
        descriptionEn="Review non-secret integration settings and simulated clearance and reporting interfaces."
        icon="◇"
        titleAr="ملف هيئة الزكاة والضريبة"
        titleEn="ZATCA profile"
      />
      {profile ? (
        <div className="compliance-profile-layout">
          <article className="compliance-profile-card">
            <div className="compliance-profile-card__top">
              <span aria-hidden="true">◇</span>
              <StatusChip value={profile.status} />
            </div>
            <span className="compliance-eyebrow">
              {copy(ar, "المرجع الآمن", "Safe reference")}
            </span>
            <h3>{profile.environment}</h3>
            <p>{profile.disclaimer}</p>
            <dl className="compliance-definition-grid">
              <div>
                <dt>{copy(ar, "مرجع الاعتماد", "Credential reference")}</dt>
                <dd>
                  <bdi>{profile.credentialReference}</bdi>
                </dd>
              </div>
              <div>
                <dt>{copy(ar, "اعتماد الإنتاج", "Production approval")}</dt>
                <dd>
                  {profile.productionApproved
                    ? copy(ar, "معتمد", "Approved")
                    : copy(ar, "غير معتمد", "Not approved")}
                </dd>
              </div>
            </dl>
          </article>
          <article className="compliance-panel compliance-panel--editor">
            <PanelHeading
              ar={ar}
              eyebrowAr="الإعداد"
              eyebrowEn="Configuration"
              titleAr="واجهات المحاكاة"
              titleEn="Simulation interfaces"
            />
            <form
              className="compliance-form"
              onSubmit={(event) => {
                event.preventDefault();
                props.onSaveProfile(profile.id, draft);
              }}
            >
              <div className="compliance-form compliance-form--two-column">
                <Field label={copy(ar, "البيئة", "Environment")}>
                  <select
                    onChange={(event) => {
                      setDraft({ ...draft, environment: event.target.value });
                    }}
                    value={draft.environment}
                  >
                    <option>SIMULATION</option>
                    <option>SANDBOX</option>
                  </select>
                </Field>
                <Field label={copy(ar, "الحالة", "Status")}>
                  <select
                    onChange={(event) => {
                      setDraft({ ...draft, status: event.target.value });
                    }}
                    value={draft.status}
                  >
                    <option>ACTIVE</option>
                    <option>INACTIVE</option>
                    <option>PENDING</option>
                  </select>
                </Field>
              </div>
              <div className="compliance-switch-list">
                <Switch
                  checked={draft.simulation}
                  description={copy(
                    ar,
                    "يضمن بقاء جميع العمليات داخل بيئة التطوير.",
                    "Keeps every operation inside the development environment.",
                  )}
                  label={copy(ar, "وضع المحاكاة", "Simulation mode")}
                  onChange={(checked) => {
                    setDraft({ ...draft, simulation: checked });
                  }}
                />
                <Switch
                  checked={draft.clearanceEnabled}
                  description={copy(
                    ar,
                    "اختبار مسار التخليص دون إرسال خارجي.",
                    "Test the clearance path without external transmission.",
                  )}
                  label={copy(ar, "واجهة التخليص", "Clearance interface")}
                  onChange={(checked) => {
                    setDraft({ ...draft, clearanceEnabled: checked });
                  }}
                />
                <Switch
                  checked={draft.reportingEnabled}
                  description={copy(
                    ar,
                    "اختبار مسار الإبلاغ وحالات الاستجابة.",
                    "Test reporting workflows and response states.",
                  )}
                  label={copy(ar, "واجهة الإبلاغ", "Reporting interface")}
                  onChange={(checked) => {
                    setDraft({ ...draft, reportingEnabled: checked });
                  }}
                />
              </div>
              <div className="compliance-form__actions">
                <button className="compliance-button" disabled={props.busy}>
                  {copy(ar, "حفظ الإعدادات", "Save configuration")}
                </button>
              </div>
            </form>
          </article>
        </div>
      ) : (
        <article className="compliance-panel">
          <EmptyState
            ar={ar}
            textAr="لا يوجد ملف مهيأ لهذا الكيان القانوني في الخلفية."
            textEn="No backend-seeded profile exists for this legal entity."
          />
        </article>
      )}
    </section>
  );
}

function Reports(props: Props) {
  const ar = props.locale === "ar";
  const [draft, setDraft] = useState<ReportDraft>({
    legalEntityId: props.legalEntityId,
    periodStart: "",
    periodEnd: "",
  });
  return (
    <section className="compliance-section">
      <SectionHeading
        ar={ar}
        descriptionAr="أنشئ لقطة تقريرية من الفواتير وإيصالات الاستلام الموثوقة ثم راجعها قبل التثبيت."
        descriptionEn="Generate report snapshots from authoritative invoices and goods receipts, then review them before finalization."
        icon="▥"
        titleAr="تقارير ضريبة القيمة المضافة"
        titleEn="VAT reports"
      />
      <article className="compliance-panel compliance-report-builder">
        <PanelHeading
          ar={ar}
          eyebrowAr="فترة جديدة"
          eyebrowEn="New period"
          titleAr="إنشاء تقرير"
          titleEn="Generate a report"
        />
        <form
          className="compliance-form compliance-report-form"
          onSubmit={(event) => {
            event.preventDefault();
            props.onGenerate(draft);
          }}
        >
          <Field label={copy(ar, "بداية الفترة", "Period start")}>
            <input
              onChange={(event) => {
                setDraft({ ...draft, periodStart: event.target.value });
              }}
              required
              type="date"
              value={draft.periodStart}
            />
          </Field>
          <Field label={copy(ar, "نهاية الفترة", "Period end")}>
            <input
              onChange={(event) => {
                setDraft({ ...draft, periodEnd: event.target.value });
              }}
              required
              type="date"
              value={draft.periodEnd}
            />
          </Field>
          <button className="compliance-button" disabled={props.busy}>
            <span aria-hidden="true">＋</span>
            {copy(
              ar,
              "إنشاء من المصادر الموثوقة",
              "Generate from trusted sources",
            )}
          </button>
        </form>
      </article>
      <article className="compliance-panel compliance-panel--table">
        <PanelHeading
          ar={ar}
          count={props.workspace.reports.length}
          eyebrowAr="السجل"
          eyebrowEn="History"
          titleAr="التقارير المحفوظة"
          titleEn="Saved reports"
        />
        <div className="compliance-table-scroll">
          <table className="compliance-table">
            <thead>
              <tr>
                <th>{copy(ar, "الفترة", "Period")}</th>
                <th>{copy(ar, "ضريبة المخرجات", "Output VAT")}</th>
                <th>{copy(ar, "ضريبة المدخلات", "Input VAT")}</th>
                <th>{copy(ar, "صافي الضريبة", "Net VAT")}</th>
                <th>{copy(ar, "الحالة", "Status")}</th>
                <th>{copy(ar, "الإجراء", "Action")}</th>
              </tr>
            </thead>
            <tbody>
              {props.workspace.reports.map((report) => (
                <tr key={report.id}>
                  <td>
                    <strong>{report.periodStart}</strong>
                    <span className="compliance-table__secondary">
                      {report.periodEnd}
                    </span>
                  </td>
                  <td>{money(report.outputVat, props.locale)}</td>
                  <td>{money(report.inputVat, props.locale)}</td>
                  <td>
                    <strong>{money(report.netVat, props.locale)}</strong>
                  </td>
                  <td>
                    <StatusChip value={report.status} />
                  </td>
                  <td>
                    {report.status === "GENERATED" ? (
                      <button
                        className="compliance-button compliance-button--tonal"
                        disabled={props.busy}
                        onClick={() => {
                          props.onFinalize(report);
                        }}
                        type="button"
                      >
                        {copy(ar, "تثبيت", "Finalize")}
                      </button>
                    ) : (
                      <span className="compliance-table__secondary">—</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {props.workspace.reports.length === 0 ? (
          <EmptyState
            ar={ar}
            textAr="لا توجد تقارير لهذه الفترة حتى الآن."
            textEn="No VAT reports have been generated yet."
          />
        ) : null}
      </article>
    </section>
  );
}

function Invoices(props: Props) {
  const ar = props.locale === "ar";
  return (
    <section className="compliance-section">
      <SectionHeading
        ar={ar}
        descriptionAr="راجع الإجماليات الضريبية، تحقق من البنية، وابدأ إرسالاً تجريبياً إلى محاكي الهيئة."
        descriptionEn="Review tax totals, validate invoice structure, and begin a simulated ZATCA submission."
        icon="▤"
        titleAr="الفواتير الضريبية"
        titleEn="Tax invoices"
      />
      <article className="compliance-panel compliance-panel--table">
        <PanelHeading
          ar={ar}
          count={props.workspace.invoices.length}
          eyebrowAr="مساحة العمل"
          eyebrowEn="Workspace"
          titleAr="الفواتير الصادرة"
          titleEn="Issued invoices"
        />
        <div className="compliance-table-scroll">
          <table className="compliance-table compliance-table--invoices">
            <thead>
              <tr>
                <th>{copy(ar, "الفاتورة", "Invoice")}</th>
                <th>{copy(ar, "تاريخ الإصدار", "Issued")}</th>
                <th>{copy(ar, "قبل الضريبة", "Tax exclusive")}</th>
                <th>{copy(ar, "الضريبة", "VAT")}</th>
                <th>{copy(ar, "الإجمالي", "Total")}</th>
                <th>{copy(ar, "الإجراءات", "Actions")}</th>
              </tr>
            </thead>
            <tbody>
              {props.workspace.invoices.map((invoice) => (
                <tr key={invoice.id}>
                  <td>
                    <strong>
                      <bdi>{invoice.invoiceNumber}</bdi>
                    </strong>
                    <span className="compliance-table__secondary">
                      {invoice.simulation
                        ? copy(ar, "محاكاة", "Simulation")
                        : invoice.status}
                    </span>
                  </td>
                  <td>
                    <time dateTime={invoice.issuedAt}>
                      {formatDate(invoice.issuedAt, props.locale)}
                    </time>
                  </td>
                  <td>{money(invoice.taxExclusiveTotal, props.locale)}</td>
                  <td>{money(invoice.taxTotal, props.locale)}</td>
                  <td>
                    <strong>
                      {money(invoice.taxInclusiveTotal, props.locale)}
                    </strong>
                  </td>
                  <td>
                    <div className="compliance-row-actions">
                      <button
                        className="compliance-button compliance-button--tonal"
                        disabled={props.busy}
                        onClick={() => {
                          props.onValidate(invoice.id);
                        }}
                        type="button"
                      >
                        {copy(ar, "تحقق", "Validate")}
                      </button>
                      <button
                        className="compliance-button"
                        disabled={props.busy}
                        onClick={() => {
                          props.onSubmit(invoice.id);
                        }}
                        type="button"
                      >
                        {copy(ar, "إرسال تجريبي", "Simulate")}
                      </button>
                      <a
                        className="compliance-file-link"
                        href={generatedOperationPath("invoicePdf", {
                          path: { invoiceId: invoice.id },
                        })}
                      >
                        PDF
                      </a>
                      <a
                        className="compliance-file-link"
                        href={generatedOperationPath("invoiceXml", {
                          path: { invoiceId: invoice.id },
                        })}
                      >
                        XML
                      </a>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {props.workspace.invoices.length === 0 ? (
          <EmptyState
            ar={ar}
            textAr="لا توجد فواتير ضريبية متاحة لهذا النطاق."
            textEn="No tax invoices are available for this scope."
          />
        ) : null}
      </article>
      {props.currentSubmission ? (
        <Submission {...props} detail={false} />
      ) : null}
    </section>
  );
}

function Submission(props: Props & { readonly detail: boolean }) {
  const ar = props.locale === "ar";
  const submission = props.currentSubmission;
  if (!submission)
    return (
      <section className="compliance-submission-detail">
        <SpaLink className="compliance-back-link" href="/finance/tax/invoices">
          <span aria-hidden="true">{ar ? "→" : "←"}</span>
          {copy(ar, "العودة إلى الفواتير", "Back to invoices")}
        </SpaLink>
        <article className="compliance-panel">
          <EmptyState
            ar={ar}
            textAr="لم يتم تحديد نتيجة إرسال لعرضها."
            textEn="No submission result is selected."
          />
        </article>
      </section>
    );
  const submissionId = submission.id;
  return (
    <section
      aria-labelledby="submission-title"
      className={`compliance-submission ${props.detail ? "compliance-submission--detail" : ""}`}
    >
      {props.detail ? (
        <SpaLink className="compliance-back-link" href="/finance/tax/invoices">
          <span aria-hidden="true">{ar ? "→" : "←"}</span>
          {copy(ar, "العودة إلى الفواتير", "Back to invoices")}
        </SpaLink>
      ) : null}
      <header className="compliance-submission-hero">
        <div className="compliance-submission-hero__icon" aria-hidden="true">
          {statusTone(submission.status) === "success" ? "✓" : "↗"}
        </div>
        <div className="compliance-submission-hero__copy">
          <span className="compliance-eyebrow">
            {copy(ar, "نتيجة الإرسال التجريبي", "Simulation result")}
          </span>
          <h2 id="submission-title">
            {copy(ar, "تفاصيل عملية الهيئة", "ZATCA submission detail")}
          </h2>
          <p>
            {copy(
              ar,
              "تفاصيل المحاولة وحالتها ومخرجات التحقق ضمن بيئة التطوير فقط.",
              "Attempt status, outcome, and validation information for this development-only workflow.",
            )}
          </p>
        </div>
        <StatusChip value={submission.status} />
      </header>
      <div className="compliance-submission-grid">
        <DetailCard
          icon="◎"
          label={copy(ar, "النتيجة", "Outcome")}
          value={
            submission.outcome
              ? humanize(submission.outcome)
              : copy(ar, "قيد الانتظار", "Pending")
          }
        />
        <DetailCard
          icon="#"
          label={copy(ar, "عدد المحاولات", "Attempts")}
          value={String(submission.attemptCount)}
        />
        <DetailCard
          icon="↻"
          label={copy(ar, "المحاولة التالية", "Next retry")}
          value={
            submission.nextRetryAt
              ? formatDateTime(submission.nextRetryAt, props.locale)
              : "—"
          }
        />
        <DetailCard
          bidi
          icon="⌁"
          label={copy(ar, "المرجع الخارجي", "External reference")}
          value={submission.externalReference ?? "—"}
        />
      </div>
      {submission.validationViolations.length > 0 ? (
        <article className="compliance-violations">
          <div className="compliance-violations__heading">
            <span aria-hidden="true">!</span>
            <div>
              <h3>{copy(ar, "ملاحظات التحقق", "Validation findings")}</h3>
              <p>
                {copy(
                  ar,
                  "راجع هذه الملاحظات قبل إعادة المحاولة.",
                  "Review these findings before another attempt.",
                )}
              </p>
            </div>
          </div>
          <ul>
            {submission.validationViolations.map((violation) => (
              <li key={violation}>{violation}</li>
            ))}
          </ul>
        </article>
      ) : (
        <article className="compliance-validation-clear">
          <span aria-hidden="true">✓</span>
          <div>
            <h3>{copy(ar, "لا توجد ملاحظات تحقق", "Validation is clear")}</h3>
            <p>
              {copy(
                ar,
                "لم يُرجع المحاكي أي مخالفات بنيوية لهذه المحاولة.",
                "The simulator returned no structural findings for this attempt.",
              )}
            </p>
          </div>
        </article>
      )}
      {submissionId && submission.status === "REQUESTED" ? (
        <article className="compliance-outcome-panel">
          <div>
            <span className="compliance-eyebrow">DEV_SUPER_ADMIN</span>
            <h3>{copy(ar, "محاكاة نتيجة الهيئة", "Simulate ZATCA outcome")}</h3>
            <p>
              {copy(
                ar,
                "اختر استجابة لتجربة مسارات القبول والرفض وإعادة المحاولة.",
                "Choose a response to exercise accepted, rejected, delayed, and timeout paths.",
              )}
            </p>
          </div>
          <div className="compliance-outcome-actions">
            {["accepted", "rejected", "delay", "timeout"].map((outcome) => (
              <button
                className={`compliance-button compliance-outcome--${outcome}`}
                disabled={props.busy}
                key={outcome}
                onClick={() => {
                  props.onOutcome(submissionId, outcome);
                }}
                type="button"
              >
                {humanize(outcome)}
              </button>
            ))}
          </div>
        </article>
      ) : null}
      {submissionId &&
      (submission.status === "RETRYABLE_FAILURE" ||
        submission.status === "TIMEOUT") ? (
        <div className="compliance-detail-actions">
          <button
            className="compliance-button"
            disabled={props.busy}
            onClick={() => {
              props.onRetry(submissionId);
            }}
            type="button"
          >
            <span aria-hidden="true">↻</span>
            {copy(ar, "إعادة محاولة الإرسال", "Retry submission")}
          </button>
        </div>
      ) : null}
    </section>
  );
}

function PanelHeading({
  ar,
  count,
  eyebrowAr,
  eyebrowEn,
  titleAr,
  titleEn,
}: {
  readonly ar: boolean;
  readonly count?: number;
  readonly eyebrowAr: string;
  readonly eyebrowEn: string;
  readonly titleAr: string;
  readonly titleEn: string;
}) {
  return (
    <div className="compliance-panel__heading">
      <div>
        <span>{copy(ar, eyebrowAr, eyebrowEn)}</span>
        <h3>{copy(ar, titleAr, titleEn)}</h3>
      </div>
      {count === undefined ? null : (
        <span className="compliance-count-chip">{count}</span>
      )}
    </div>
  );
}

function Field({
  children,
  label,
}: {
  readonly children: ReactNode;
  readonly label: string;
}) {
  return (
    <label className="compliance-field">
      <span>{label}</span>
      {children}
    </label>
  );
}

function Switch({
  checked,
  description,
  label,
  onChange,
}: {
  readonly checked: boolean;
  readonly description: string;
  readonly label: string;
  readonly onChange: (checked: boolean) => void;
}) {
  return (
    <label className="compliance-switch">
      <span className="compliance-switch__copy">
        <strong>{label}</strong>
        <small>{description}</small>
      </span>
      <input
        aria-label={label}
        checked={checked}
        onChange={(event) => {
          onChange(event.target.checked);
        }}
        type="checkbox"
      />
      <span aria-hidden="true" className="compliance-switch__track">
        <span />
      </span>
    </label>
  );
}

function DetailCard({
  bidi = false,
  icon,
  label,
  value,
}: {
  readonly bidi?: boolean;
  readonly icon: string;
  readonly label: string;
  readonly value: string;
}) {
  return (
    <article className="compliance-detail-card">
      <span aria-hidden="true" className="compliance-detail-card__icon">
        {icon}
      </span>
      <div>
        <span>{label}</span>
        {bidi ? <bdi>{value}</bdi> : <strong>{value}</strong>}
      </div>
    </article>
  );
}

function EmptyState({
  ar,
  textAr,
  textEn,
}: {
  readonly ar: boolean;
  readonly textAr: string;
  readonly textEn: string;
}) {
  return (
    <div className="compliance-empty" role="status">
      <span aria-hidden="true">◇</span>
      <strong>{copy(ar, "لا توجد بيانات", "Nothing here yet")}</strong>
      <p>{copy(ar, textAr, textEn)}</p>
    </div>
  );
}

function statusTone(
  value: string,
): "success" | "warning" | "error" | "info" | "neutral" {
  const normalized = value.toUpperCase();
  if (["ACTIVE", "ACCEPTED", "COMPLETED", "FINALIZED"].includes(normalized))
    return "success";
  if (
    ["FAILED", "REJECTED", "TIMEOUT", "RETRYABLE_FAILURE"].includes(normalized)
  )
    return "error";
  if (["PENDING", "REQUESTED", "DELAYED", "GENERATED"].includes(normalized))
    return "warning";
  if (["ISSUED", "VALIDATED", "SIMULATION", "SANDBOX"].includes(normalized))
    return "info";
  return "neutral";
}

function humanize(value: string): string {
  const normalized = value.replaceAll("_", " ").toLocaleLowerCase();
  return normalized.charAt(0).toLocaleUpperCase() + normalized.slice(1);
}

function formatRate(value: string, locale: "ar" | "en"): string {
  const number = Number(value);
  return Number.isFinite(number)
    ? new Intl.NumberFormat(locale === "ar" ? "ar-SA" : "en-SA", {
        style: "percent",
        maximumFractionDigits: 3,
      }).format(number)
    : value;
}

function formatDate(value: string, locale: "ar" | "en"): string {
  const date = new Date(value);
  return Number.isNaN(date.valueOf())
    ? value
    : new Intl.DateTimeFormat(locale === "ar" ? "ar-SA" : "en-SA", {
        dateStyle: "medium",
      }).format(date);
}

function formatDateTime(value: string, locale: "ar" | "en"): string {
  const date = new Date(value);
  return Number.isNaN(date.valueOf())
    ? value
    : new Intl.DateTimeFormat(locale === "ar" ? "ar-SA" : "en-SA", {
        dateStyle: "medium",
        timeStyle: "short",
        timeZone: "Asia/Riyadh",
      }).format(date);
}

export default TaxSimulatorPage;
