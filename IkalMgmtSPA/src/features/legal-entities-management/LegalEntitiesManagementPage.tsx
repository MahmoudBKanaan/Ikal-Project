import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { BrandsAdministrationNav } from "@features/brands-management/BrandsAdministrationNav";
import { CanonicalLocationFields } from "@features/outlets-management/CanonicalLocationFields";
import {
  LifecycleConfirmDialog,
  ManagementFormDialog,
  ManagementStateBanner,
} from "@shared/ui/management-workspace";
import {
  optionalText,
  textValue,
  useSearchQuery,
} from "@shared/ui/management-workspace-utils";
import type { LegalEntityWriteRequest } from "./api";
import type { LegalEntitiesManagementState, ManagedLegalEntity } from "./model";

export function LegalEntitiesManagementPage({
  locale,
  scope,
  state = { kind: "disabled" },
  canRead = false,
  canManage = false,
  onCreate,
  onUpdate,
  onActivate,
  onDeactivate,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: LegalEntitiesManagementState;
  readonly canRead?: boolean;
  readonly canManage?: boolean;
  readonly onCreate?: (request: LegalEntityWriteRequest) => Promise<void>;
  readonly onUpdate?: (
    id: string,
    request: LegalEntityWriteRequest,
  ) => Promise<void>;
  readonly onActivate?: (id: string) => Promise<void>;
  readonly onDeactivate?: (id: string, reason: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  const search = useSearchQuery();
  const [editor, setEditor] = useState<ManagedLegalEntity | "create" | null>(
    null,
  );
  const [lifecycle, setLifecycle] = useState<ManagedLegalEntity | null>(null);
  const entities =
    state.kind === "success"
      ? state.entities.filter((entity) =>
          search.matches([
            entity.nameEn,
            entity.nameAr,
            entity.commercialRegistrationNumber,
            entity.city,
          ]),
        )
      : [];
  const visibleState =
    state.kind === "success" &&
    state.entities.length > 0 &&
    entities.length === 0
      ? ({ kind: "filtered-empty" } as const)
      : state;
  const selected =
    entities[0] ?? (state.kind === "success" ? state.entities[0] : undefined);
  const totalEntities = state.kind === "success" ? state.entities.length : 0;
  const activeEntities =
    state.kind === "success"
      ? state.entities.filter((entity) => entity.status === "ACTIVE").length
      : 0;
  const vatReadyEntities =
    state.kind === "success"
      ? state.entities.filter((entity) => entity.vatReady).length
      : 0;
  void scope;
  return (
    <section
      aria-labelledby="legal-entities-title"
      className="legal-entities-page"
    >
      <div className="legal-entities-page__admin-nav">
        <BrandsAdministrationNav locale={locale} />
      </div>
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "الكيانات القانونية"] : ["Home", "Legal entities"]
        }
        title={ar ? "إدارة الكيانات القانونية" : "Legal Entity Management"}
      />

      <header className="legal-entities-hero">
        <div className="legal-entities-hero__copy">
          <span className="legal-entities-hero__icon" aria-hidden="true">
            <svg viewBox="0 0 24 24">
              <path d="M4 21V3h10v4h6v14h-7v-4h-2v4H4Zm2-2h3v-4h6v4h3V9h-6V5H6v14Zm2-8V9h2v2H8Zm0-4V5h2v2H8Zm6 6v-2h2v2h-2Z" />
            </svg>
          </span>
          <div>
            <span className="legal-entities-hero__eyebrow">
              {ar ? "الهيكل المؤسسي" : "Corporate structure"}
            </span>
            <h1 id="legal-entities-title">
              {ar ? "إدارة الكيانات القانونية" : "Legal Entity Management"}
            </h1>
            <p>
              {ar
                ? "إدارة الهوية النظامية والتسجيلات الضريبية والعلاقات التشغيلية لكل كيان."
                : "Manage statutory identity, tax registrations, and operating relationships for every entity."}
            </p>
          </div>
        </div>
        <div
          className="legal-entities-hero__metrics"
          aria-label={ar ? "ملخص الكيانات" : "Entity summary"}
        >
          <Metric label={ar ? "الإجمالي" : "Total"} value={totalEntities} />
          <Metric label={ar ? "نشط" : "Active"} value={activeEntities} />
          <Metric
            label={ar ? "جاهز للضريبة" : "VAT ready"}
            value={vatReadyEntities}
          />
        </div>
      </header>

      {visibleState.kind === "success" ? null : (
        <div className="legal-entities-state">
          <ManagementStateBanner
            kind={visibleState.kind}
            labels={{
              empty: ar ? "لا توجد كيانات قانونية" : "No legal entities",
              success: ar ? "الكيانات القانونية" : "Legal entities",
            }}
            locale={locale}
          />
        </div>
      )}

      {canRead || canManage ? (
        <section
          aria-label={ar ? "أدوات الكيانات القانونية" : "Legal entity tools"}
          className="legal-entities-toolbar"
        >
          <label className="legal-entities-search">
            <span className="legal-entities-search__icon" aria-hidden="true">
              <svg viewBox="0 0 24 24">
                <path d="m19.6 21-6.3-6.3a7.5 7.5 0 1 1 1.4-1.4l6.3 6.3-1.4 1.4ZM8.5 14A5.5 5.5 0 1 0 8.5 3a5.5 5.5 0 0 0 0 11Z" />
              </svg>
            </span>
            <span className="visually-hidden">{ar ? "بحث" : "Search"}</span>
            <input
              aria-label={ar ? "بحث" : "Search"}
              onChange={(event) => {
                search.setQuery(event.target.value);
              }}
              placeholder={
                ar
                  ? "ابحث بالاسم أو السجل أو المدينة"
                  : "Search by name, registration, or city"
              }
              type="search"
              value={search.query}
            />
          </label>
          {canManage && onCreate !== undefined ? (
            <button
              className="legal-entities-create-button"
              onClick={() => {
                setEditor("create");
              }}
              type="button"
            >
              <span aria-hidden="true">+</span>
              {ar ? "إنشاء كيان قانوني" : "Create legal entity"}
            </button>
          ) : null}
        </section>
      ) : null}

      {state.kind === "success" ? (
        <ul className="legal-entity-grid">
          {entities.map((entity) => (
            <li key={entity.id}>
              <article className="legal-entity-card">
                <header className="legal-entity-card__header">
                  <div className="legal-entity-card__identity">
                    <span
                      className="legal-entity-card__monogram"
                      aria-hidden="true"
                    >
                      {(ar ? entity.nameAr : entity.nameEn)
                        .trim()
                        .slice(0, 1)
                        .toUpperCase() || "I"}
                    </span>
                    <div>
                      <span className="legal-entity-card__label">
                        {ar ? "كيان قانوني" : "Legal entity"}
                      </span>
                      <h2>{ar ? entity.nameAr : entity.nameEn}</h2>
                      <p lang={ar ? "en" : "ar"}>
                        {ar ? entity.nameEn : entity.nameAr}
                      </p>
                    </div>
                  </div>
                  <span
                    className={`legal-entity-status legal-entity-status--${entity.status.toLowerCase()}`}
                  >
                    <span aria-hidden="true" />
                    {entity.status === "ACTIVE"
                      ? ar
                        ? "نشط"
                        : "Active"
                      : ar
                        ? "موقوف"
                        : "Suspended"}
                  </span>
                </header>

                <div className="legal-entity-card__body">
                  <section
                    aria-label={ar ? "بيانات التسجيل" : "Registration details"}
                    className="legal-entity-section-card"
                  >
                    <SectionHeading
                      description={
                        ar
                          ? "المعرفات النظامية والضريبية"
                          : "Statutory and tax identifiers"
                      }
                      index="01"
                      title={ar ? "بيانات التسجيل" : "Registration details"}
                    />
                    <dl className="legal-entity-data-grid">
                      <EntityDataField
                        label={ar ? "السجل التجاري" : "Commercial registration"}
                        value={entity.commercialRegistrationNumber ?? "—"}
                      />
                      <EntityDataField
                        label={ar ? "الرقم الضريبي" : "VAT number"}
                        value={entity.vatRegistrationNumber ?? "—"}
                      />
                      <EntityDataField
                        label={ar ? "جاهزية الضريبة" : "VAT readiness"}
                        value={
                          entity.vatReady
                            ? ar
                              ? "جاهز"
                              : "Ready"
                            : ar
                              ? "غير مكتمل"
                              : "Incomplete"
                        }
                      />
                      <EntityDataField
                        label={ar ? "إصدار السجل" : "Record version"}
                        value={String(entity.version)}
                      />
                    </dl>
                  </section>

                  <section
                    aria-label={ar ? "العنوان النظامي" : "Registered address"}
                    className="legal-entity-section-card"
                  >
                    <SectionHeading
                      description={
                        ar
                          ? "الموقع والعنوان المسجل"
                          : "Registered location and address"
                      }
                      index="02"
                      title={ar ? "العنوان النظامي" : "Registered address"}
                    />
                    <dl className="legal-entity-data-grid">
                      <EntityDataField
                        label={ar ? "المدينة" : "City"}
                        value={entity.city ?? "—"}
                      />
                      <EntityDataField
                        label={ar ? "الدولة" : "Country"}
                        value={entity.countryCode}
                      />
                      <EntityDataField
                        label={ar ? "الشارع والمبنى" : "Street and building"}
                        value={
                          [entity.street, entity.buildingNumber]
                            .filter(Boolean)
                            .join(" · ") || "—"
                        }
                      />
                      <EntityDataField
                        label={ar ? "الرمز البريدي" : "Postal code"}
                        value={entity.postalCode ?? "—"}
                      />
                      <EntityDataField
                        label={ar ? "العنوان الوطني" : "National address"}
                        value={entity.nationalAddress ?? "—"}
                        wide
                      />
                    </dl>
                  </section>

                  <div className="legal-entity-relationships">
                    <RelatedList
                      locale={locale}
                      title={ar ? "العلامات المرتبطة" : "Associated brands"}
                      items={entity.relatedBrands}
                    />
                    <RelatedList
                      locale={locale}
                      title={ar ? "الفروع المرتبطة" : "Associated outlets"}
                      items={entity.relatedOutlets}
                    />
                  </div>
                </div>

                {canManage ? (
                  <footer className="legal-entity-card__actions">
                    <div>
                      <span>{ar ? "إدارة السجل" : "Record management"}</span>
                      <p>
                        {ar
                          ? "تُحفظ تغييرات دورة الحياة في سجل التدقيق."
                          : "Lifecycle changes are preserved in the audit trail."}
                      </p>
                    </div>
                    <div className="legal-entity-card__action-buttons">
                      <button
                        className="legal-entity-card__edit-button"
                        onClick={() => {
                          setEditor(entity);
                        }}
                        type="button"
                      >
                        {ar ? "تعديل" : "Edit"}
                      </button>
                      {entity.status === "ACTIVE" ? (
                        <button
                          className="legal-entity-card__lifecycle-button"
                          onClick={() => {
                            setLifecycle(entity);
                          }}
                          type="button"
                        >
                          {ar ? "تعطيل" : "Deactivate"}
                        </button>
                      ) : (
                        <button
                          className="legal-entity-card__activate-button"
                          onClick={() => void onActivate?.(entity.id)}
                          type="button"
                        >
                          {ar ? "تفعيل" : "Activate"}
                        </button>
                      )}
                    </div>
                  </footer>
                ) : null}
              </article>
            </li>
          ))}
        </ul>
      ) : null}
      {editor === null ? null : (
        <ManagementFormDialog
          locale={locale}
          onCancel={() => {
            setEditor(null);
          }}
          onSubmit={(data) => {
            const request: LegalEntityWriteRequest = {
              legalNameEn: textValue(data, "legalNameEn"),
              legalNameAr: textValue(data, "legalNameAr"),
              commercialRegistrationNumber: optionalText(
                data,
                "commercialRegistrationNumber",
              ),
              vatRegistrationNumber: optionalText(
                data,
                "vatRegistrationNumber",
              ),
              nationalAddress: optionalText(data, "nationalAddress"),
              city: null,
              cityId: optionalText(data, "cityId"),
              neighborhoodId: optionalText(data, "neighborhoodId"),
              countryCode: textValue(data, "countryCode") || "SA",
              street: optionalText(data, "street"),
              buildingNumber: optionalText(data, "buildingNumber"),
              district: null,
              postalCode: optionalText(data, "postalCode"),
            };
            if (editor === "create") {
              void onCreate?.(request);
            } else {
              void onUpdate?.(editor.id, request);
            }
            setEditor(null);
          }}
          submitting={state.kind === "submitting"}
          title={
            editor === "create"
              ? ar
                ? "إنشاء كيان قانوني"
                : "Create legal entity"
              : ar
                ? "تعديل الكيان القانوني"
                : "Edit legal entity"
          }
        >
          <LegalEntityFields
            {...(editor === "create"
              ? selected === undefined
                ? {}
                : { entity: selected }
              : { entity: editor })}
            locale={locale}
          />
        </ManagementFormDialog>
      )}
      {lifecycle === null ? null : (
        <LifecycleConfirmDialog
          consequence={
            ar
              ? "التعطيل يوقف الاستخدام الجديد دون حذف السجلات التاريخية للطلبات أو الضرائب."
              : "Deactivation stops new use and preserves historical order and tax references."
          }
          locale={locale}
          onCancel={() => {
            setLifecycle(null);
          }}
          onConfirm={(reason) => {
            void onDeactivate?.(lifecycle.id, reason);
            setLifecycle(null);
          }}
          requireReason
          title={ar ? "تعطيل الكيان القانوني" : "Deactivate legal entity"}
        />
      )}
    </section>
  );
}

function LegalEntityFields({
  entity,
  locale,
}: {
  readonly entity?: ManagedLegalEntity;
  readonly locale: "ar" | "en";
}) {
  const ar = locale === "ar";
  return (
    <>
      <label>
        {ar ? "الاسم الإنجليزي" : "English legal name"}
        <input
          defaultValue={entity?.nameEn ?? ""}
          name="legalNameEn"
          required
        />
      </label>
      <label>
        {ar ? "الاسم العربي" : "Arabic legal name"}
        <input
          defaultValue={entity?.nameAr ?? ""}
          name="legalNameAr"
          required
        />
      </label>
      <label>
        {ar ? "السجل التجاري" : "Commercial registration"}
        <input
          defaultValue={entity?.commercialRegistrationNumber ?? ""}
          name="commercialRegistrationNumber"
        />
      </label>
      <label>
        {ar ? "الرقم الضريبي" : "VAT registration"}
        <input
          defaultValue={entity?.vatRegistrationNumber ?? ""}
          name="vatRegistrationNumber"
        />
      </label>
      <label>
        {ar ? "العنوان الوطني" : "National address"}
        <textarea
          defaultValue={entity?.nationalAddress ?? ""}
          name="nationalAddress"
        />
      </label>
      <CanonicalLocationFields
        initialCityId={entity?.cityId ?? ""}
        initialNeighborhoodId={entity?.neighborhoodId ?? ""}
        locale={locale}
        neighborhoodRequired
      />
      <label>
        {ar ? "رمز الدولة" : "Country code"}
        <input
          defaultValue={entity?.countryCode ?? "SA"}
          maxLength={2}
          name="countryCode"
          required
        />
      </label>
      <label>
        {ar ? "الشارع" : "Street"}
        <input defaultValue={entity?.street ?? ""} name="street" />
      </label>
      <label>
        {ar ? "رقم المبنى" : "Building number"}
        <input
          defaultValue={entity?.buildingNumber ?? ""}
          name="buildingNumber"
        />
      </label>
      <label>
        {ar ? "الرمز البريدي" : "Postal code"}
        <input defaultValue={entity?.postalCode ?? ""} name="postalCode" />
      </label>
    </>
  );
}

function Metric({
  label,
  value,
}: {
  readonly label: string;
  readonly value: number;
}) {
  return (
    <span className="legal-entities-metric">
      <strong>{value}</strong>
      <span>{label}</span>
    </span>
  );
}

function SectionHeading({
  index,
  title,
  description,
}: {
  readonly index: string;
  readonly title: string;
  readonly description: string;
}) {
  return (
    <header className="legal-entity-section-card__header">
      <span aria-hidden="true">{index}</span>
      <div>
        <h3>{title}</h3>
        <p>{description}</p>
      </div>
    </header>
  );
}

function EntityDataField({
  label,
  value,
  wide = false,
}: {
  readonly label: string;
  readonly value: string;
  readonly wide?: boolean;
}) {
  return (
    <div
      className={
        wide
          ? "legal-entity-data-block legal-entity-data-block--wide"
          : "legal-entity-data-block"
      }
    >
      <dt>{label}</dt>
      <dd>
        <bdi>{value}</bdi>
      </dd>
    </div>
  );
}

function RelatedList({
  items,
  locale,
  title,
}: {
  readonly items: readonly {
    readonly id: string;
    readonly nameEn: string;
    readonly nameAr: string;
  }[];
  readonly locale: "ar" | "en";
  readonly title: string;
}) {
  return (
    <section className="legal-entity-related-card">
      <header>
        <span aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <path d="M7 11a4 4 0 1 1 0-8 4 4 0 0 1 0 8Zm10-1a3 3 0 1 1 0-6 3 3 0 0 1 0 6ZM1 21v-3c0-3 2.7-5 6-5s6 2 6 5v3H1Zm14 0v-3c0-1.5-.5-2.8-1.4-3.8A6.8 6.8 0 0 1 17 13c3 0 6 1.8 6 5v3h-8Z" />
          </svg>
        </span>
        <div>
          <h3>{title}</h3>
          <p>
            {locale === "ar"
              ? `${String(items.length)} علاقات مسجلة`
              : `${String(items.length)} registered relationship${items.length === 1 ? "" : "s"}`}
          </p>
        </div>
      </header>
      {items.length === 0 ? (
        <p className="legal-entity-related-card__empty">
          {locale === "ar" ? "لا توجد علاقات" : "No relationships"}
        </p>
      ) : (
        <ul>
          {items.map((item) => (
            <li key={item.id}>
              <span aria-hidden="true" />
              {locale === "ar" ? item.nameAr : item.nameEn}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
