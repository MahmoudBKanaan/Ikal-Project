import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  LifecycleConfirmDialog,
  ManagementFormDialog,
} from "@shared/ui/management-workspace";
import { optionalText, textValue } from "@shared/ui/management-workspace-utils";
import type { BrandsManagementState } from "./model";
import type { BrandWriteRequest } from "./api";
import { BrandContactManager } from "./BrandContactManager";
import { BrandDestinationsManager } from "./BrandDestinationsManager";
import { BrandsAdministrationNav } from "./BrandsAdministrationNav";
export function BrandsManagementPage({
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
  readonly state?: BrandsManagementState;
  readonly canRead?: boolean;
  readonly canManage?: boolean;
  readonly onCreate?: (request: BrandWriteRequest) => Promise<void>;
  readonly onUpdate?: (id: string, request: BrandWriteRequest) => Promise<void>;
  readonly onActivate?: (id: string) => Promise<void>;
  readonly onDeactivate?: (id: string, reason: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  const [editor, setEditor] = useState<"create" | { id: string } | null>(null);
  const [deactivating, setDeactivating] = useState<string | null>(null);
  const editingBrand =
    editor !== null && editor !== "create" && state.kind === "success"
      ? state.brands.find((brand) => brand.id === editor.id)
      : undefined;
  void scope;
  return (
    <section
      className="brands-management-page"
      aria-labelledby="brands-management-title"
    >
      <BrandsAdministrationNav locale={locale} />
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "إدارة العلامات"] : ["Home", "Brands management"]
        }
        title={ar ? "إدارة العلامات التجارية" : "Brands Management"}
      />
      <h1 id="brands-management-title">
        {ar ? "إدارة العلامات التجارية" : "Brands Management"}
      </h1>
      {canManage && onCreate !== undefined ? (
        <button
          onClick={() => {
            setEditor("create");
          }}
          type="button"
        >
          {ar ? "إنشاء علامة" : "Create brand"}
        </button>
      ) : null}
      <div className="brands-management-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{stateMessage(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <ul className="brands-management-list">
              {state.brands.map((brand) => (
                <li key={brand.id}>
                  <strong>{ar ? brand.name.ar : brand.name.en}</strong>
                  <dl>
                    <div>
                      <dt>{ar ? "الرمز" : "Code"}</dt>
                      <dd>
                        <bdi>{brand.code}</bdi>
                      </dd>
                    </div>
                    <div>
                      <dt>{ar ? "الحالة" : "Status"}</dt>
                      <dd>{brand.status}</dd>
                    </div>
                    <div>
                      <dt>{ar ? "المعرّف" : "Identifier"}</dt>
                      <dd>
                        <bdi>{brand.id}</bdi>
                      </dd>
                    </div>
                  </dl>
                  <BrandDestinationsManager
                    brandId={brand.id}
                    canManage={canManage}
                    locale={locale}
                  />
                  {canManage ? (
                    <div className="brand-actions">
                      <button
                        disabled={onUpdate === undefined}
                        onClick={() => {
                          setEditor({ id: brand.id });
                        }}
                        type="button"
                      >
                        {ar ? "تعديل" : "Edit"}
                      </button>
                      {brand.status === "ACTIVE" ? (
                        <button
                          disabled={onDeactivate === undefined}
                          onClick={() => {
                            setDeactivating(brand.id);
                          }}
                          type="button"
                        >
                          {ar ? "تعطيل" : "Deactivate"}
                        </button>
                      ) : (
                        <button
                          disabled={onActivate === undefined}
                          onClick={() => void onActivate?.(brand.id)}
                          type="button"
                        >
                          {ar ? "تفعيل" : "Activate"}
                        </button>
                      )}
                    </div>
                  ) : null}
                  {canRead || canManage ? (
                    <BrandContactManager
                      brandId={brand.id}
                      canManage={canManage}
                      canRead={canRead || canManage}
                      locale={locale}
                    />
                  ) : null}
                </li>
              ))}
            </ul>
          ) : state.kind === "disabled" ? (
            <p>
              {ar
                ? "لا يتم تحميل بيانات العلامات حتى اعتماد العقد والصلاحيات."
                : "Brand data is not loaded until contracts and permissions are approved."}
            </p>
          ) : null}
        </section>
        <aside aria-label={ar ? "حالة التفعيل" : "Activation status"}>
          <h2>{ar ? "حالة الوحدة" : "Module status"}</h2>
          <p>
            {state.kind === "disabled"
              ? ar
                ? "موقوفة بأمان"
                : "Safely disabled"
              : ar
                ? "متصلة بالخادم"
                : "Backend connected"}
          </p>
        </aside>
      </div>
      {editor === null ? null : (
        <ManagementFormDialog
          locale={locale}
          onCancel={() => {
            setEditor(null);
          }}
          onSubmit={(data) => {
            const request: BrandWriteRequest = {
              nameEn: textValue(data, "nameEn"),
              nameAr: textValue(data, "nameAr"),
              ...(editor === "create"
                ? { brandCode: textValue(data, "brandCode") }
                : editingBrand
                  ? { brandCode: editingBrand.code }
                  : {}),
              brandType: textValue(data, "brandType") || "RESTAURANT",
              positioning: optionalText(data, "positioning"),
              descriptionEn: optionalText(data, "descriptionEn"),
              descriptionAr: optionalText(data, "descriptionAr"),
              legalEntityId: optionalText(data, "legalEntityId"),
            };
            if (editor === "create") void onCreate?.(request);
            else void onUpdate?.(editor.id, request);
            setEditor(null);
          }}
          title={
            editor === "create"
              ? ar
                ? "إنشاء علامة"
                : "Create brand"
              : ar
                ? "تعديل العلامة"
                : "Edit brand"
          }
        >
          <label>
            English name
            <input
              defaultValue={editingBrand?.name.en}
              name="nameEn"
              required
            />
          </label>
          <label>
            الاسم العربي
            <input
              defaultValue={editingBrand?.name.ar}
              name="nameAr"
              required
            />
          </label>
          <label>
            {ar ? "رمز العلامة" : "Brand code"}
            <input
              defaultValue={editingBrand?.code}
              disabled={editor !== "create"}
              name="brandCode"
              required={editor === "create"}
            />
          </label>
          <label>
            {ar ? "النوع" : "Type"}
            <input
              defaultValue={editingBrand?.type ?? "RESTAURANT"}
              name="brandType"
            />
          </label>
          <label>
            {ar ? "التموضع" : "Positioning"}
            <input
              defaultValue={editingBrand?.positioning ?? "CORE"}
              name="positioning"
            />
          </label>
          <label>
            {ar ? "الكيان القانوني" : "Legal entity"}
            <input
              defaultValue={editingBrand?.legalEntityId ?? ""}
              name="legalEntityId"
            />
          </label>
          <label>
            Description EN
            <textarea
              defaultValue={editingBrand?.description.en ?? ""}
              name="descriptionEn"
            />
          </label>
          <label>
            الوصف العربي
            <textarea
              defaultValue={editingBrand?.description.ar ?? ""}
              name="descriptionAr"
            />
          </label>
        </ManagementFormDialog>
      )}
      {deactivating === null ? null : (
        <LifecycleConfirmDialog
          consequence={
            ar
              ? "تعطيل العلامة يخفيها من القنوات العامة ويحفظ السجلات التاريخية."
              : "Deactivating a brand hides it from public channels and preserves historical records."
          }
          locale={locale}
          onCancel={() => {
            setDeactivating(null);
          }}
          onConfirm={(reason) => {
            void onDeactivate?.(deactivating, reason);
            setDeactivating(null);
          }}
          requireReason
          title={ar ? "تعطيل العلامة" : "Deactivate brand"}
        />
      )}
    </section>
  );
}

function stateMessage(
  kind: BrandsManagementState["kind"],
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل العلامات", "Loading brands"],
    empty: ["لا توجد علامات", "No brands"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching brands"],
    "permission-limited": ["الوصول غير متاح", "Brand access is unavailable"],
    validation: ["تعذر التحقق من البيانات", "Brand validation failed"],
    conflict: ["تغيرت العلامة على الخادم", "Brand changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة العلامات غير متاحة",
      "Brand service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["إدارة العلامات غير متاحة", "Brands Management is unavailable"],
    submitting: ["جارٍ حفظ العلامة", "Saving brand"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["العلامات التجارية", "Brands"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: BrandsManagementState["kind"]): boolean {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}
export default BrandsManagementPage;
