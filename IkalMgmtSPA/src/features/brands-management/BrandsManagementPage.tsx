import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { BrandsManagementState } from "./model";
import type { BrandWriteRequest } from "./api";
export function BrandsManagementPage({
  locale,
  scope,
  state = { kind: "disabled" },
  canManage = false,
  onCreate,
  onUpdate,
  onActivate,
  onDeactivate,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: BrandsManagementState;
  readonly canManage?: boolean;
  readonly onCreate?: (request: BrandWriteRequest) => Promise<void>;
  readonly onUpdate?: (id: string, request: BrandWriteRequest) => Promise<void>;
  readonly onActivate?: (id: string) => Promise<void>;
  readonly onDeactivate?: (id: string, reason: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section
      className="brands-management-page"
      aria-labelledby="brands-management-title"
    >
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
            const nameEn = window.prompt("English name");
            const nameAr = window.prompt("الاسم العربي");
            const brandCode = window.prompt(ar ? "رمز العلامة" : "Brand code");
            if (nameEn?.trim() && nameAr?.trim() && brandCode?.trim()) {
              void onCreate({
                nameEn: nameEn.trim(),
                nameAr: nameAr.trim(),
                brandCode: brandCode.trim(),
                brandType: "RESTAURANT",
                positioning: "CORE",
                descriptionEn: null,
                descriptionAr: null,
              });
            }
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
                  {canManage ? (
                    <div className="brand-actions">
                      <button
                        disabled={onUpdate === undefined}
                        onClick={() => {
                          const nameEn = window.prompt(
                            "English name",
                            brand.name.en,
                          );
                          const nameAr = window.prompt(
                            "الاسم العربي",
                            brand.name.ar,
                          );
                          if (nameEn?.trim() && nameAr?.trim()) {
                            void onUpdate?.(brand.id, {
                              nameEn: nameEn.trim(),
                              nameAr: nameAr.trim(),
                              brandType: brand.type,
                              positioning: brand.positioning,
                              descriptionEn: brand.description.en,
                              descriptionAr: brand.description.ar,
                              legalEntityId: brand.legalEntityId,
                              status: brand.status,
                            });
                          }
                        }}
                        type="button"
                      >
                        {ar ? "تعديل" : "Edit"}
                      </button>
                      {brand.status === "ACTIVE" ? (
                        <button
                          disabled={onDeactivate === undefined}
                          onClick={() => {
                            const reason = window.prompt(
                              ar ? "سبب التعطيل" : "Deactivation reason",
                            );
                            if (
                              reason?.trim() &&
                              window.confirm(
                                ar ? "تأكيد التعطيل؟" : "Confirm deactivation?",
                              )
                            ) {
                              void onDeactivate?.(brand.id, reason.trim());
                            }
                          }}
                          type="button"
                        >
                          {ar ? "تعطيل" : "Deactivate"}
                        </button>
                      ) : (
                        <button
                          disabled={onActivate === undefined}
                          onClick={() => {
                            if (
                              window.confirm(
                                ar ? "تأكيد التفعيل؟" : "Confirm activation?",
                              )
                            )
                              void onActivate?.(brand.id);
                          }}
                          type="button"
                        >
                          {ar ? "تفعيل" : "Activate"}
                        </button>
                      )}
                    </div>
                  ) : null}
                </li>
              ))}
            </ul>
          ) : (
            <p>
              {ar
                ? "لا يتم تحميل بيانات العلامات حتى اعتماد العقد والصلاحيات."
                : "Brand data is not loaded until contracts and permissions are approved."}
            </p>
          )}
        </section>
        <aside aria-label={ar ? "حالة التفعيل" : "Activation status"}>
          <h2>{ar ? "حالة الوحدة" : "Module status"}</h2>
          <p>{ar ? "موقوفة بأمان" : "Safely disabled"}</p>
        </aside>
      </div>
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
