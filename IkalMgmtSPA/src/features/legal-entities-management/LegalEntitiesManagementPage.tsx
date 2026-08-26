import { useMemo, useState } from "react";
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
  const selected = useMemo(
    () =>
      entities[0] ?? (state.kind === "success" ? state.entities[0] : undefined),
    [entities, state],
  );
  void scope;
  return (
    <section aria-labelledby="legal-entities-title">
      <BrandsAdministrationNav locale={locale} />
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "الكيانات القانونية"] : ["Home", "Legal entities"]
        }
        title={ar ? "إدارة الكيانات القانونية" : "Legal Entity Management"}
      />
      <h1 id="legal-entities-title">
        {ar ? "إدارة الكيانات القانونية" : "Legal Entity Management"}
      </h1>
      <ManagementStateBanner
        kind={visibleState.kind}
        labels={{
          empty: ar ? "لا توجد كيانات قانونية" : "No legal entities",
          success: ar ? "الكيانات القانونية" : "Legal entities",
        }}
        locale={locale}
      />
      {canRead || canManage ? (
        <label className="md-search-control">
          <span className="visually-hidden">{ar ? "بحث" : "Search"}</span>
          <input
            aria-label={ar ? "بحث" : "Search"}
            onChange={(event) => search.setQuery(event.target.value)}
            placeholder={ar ? "بحث" : "Search"}
            type="search"
            value={search.query}
          />
        </label>
      ) : null}
      {canManage && onCreate !== undefined ? (
        <button onClick={() => setEditor("create")} type="button">
          {ar ? "إنشاء كيان قانوني" : "Create legal entity"}
        </button>
      ) : null}
      {state.kind === "success" ? (
        <ul>
          {entities.map((entity) => (
            <li key={entity.id}>
              <article>
                <h2>{ar ? entity.nameAr : entity.nameEn}</h2>
                <dl>
                  <div>
                    <dt>{ar ? "السجل التجاري" : "Commercial registration"}</dt>
                    <dd>
                      <bdi>{entity.commercialRegistrationNumber ?? "—"}</bdi>
                    </dd>
                  </div>
                  <div>
                    <dt>{ar ? "الرقم الضريبي" : "VAT number"}</dt>
                    <dd>
                      <bdi>{entity.vatRegistrationNumber ?? "—"}</bdi>
                    </dd>
                  </div>
                  <div>
                    <dt>{ar ? "المدينة" : "City"}</dt>
                    <dd>{entity.city ?? "—"}</dd>
                  </div>
                  <div>
                    <dt>{ar ? "الدولة" : "Country"}</dt>
                    <dd>
                      <bdi>{entity.countryCode}</bdi>
                    </dd>
                  </div>
                  <div>
                    <dt>{ar ? "الحالة" : "Status"}</dt>
                    <dd>{entity.status}</dd>
                  </div>
                </dl>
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
                {canManage ? (
                  <div>
                    <button onClick={() => setEditor(entity)} type="button">
                      {ar ? "تعديل" : "Edit"}
                    </button>
                    {entity.status === "ACTIVE" ? (
                      <button
                        onClick={() => setLifecycle(entity)}
                        type="button"
                      >
                        {ar ? "تعطيل" : "Deactivate"}
                      </button>
                    ) : (
                      <button
                        onClick={() => void onActivate?.(entity.id)}
                        type="button"
                      >
                        {ar ? "تفعيل" : "Activate"}
                      </button>
                    )}
                  </div>
                ) : null}
              </article>
            </li>
          ))}
        </ul>
      ) : null}
      {editor === null ? null : (
        <ManagementFormDialog
          locale={locale}
          onCancel={() => setEditor(null)}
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
          onCancel={() => setLifecycle(null)}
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
    <section>
      <h3>{title}</h3>
      {items.length === 0 ? (
        <p>{locale === "ar" ? "لا توجد علاقات" : "No relationships"}</p>
      ) : (
        <ul>
          {items.map((item) => (
            <li key={item.id}>{locale === "ar" ? item.nameAr : item.nameEn}</li>
          ))}
        </ul>
      )}
    </section>
  );
}
