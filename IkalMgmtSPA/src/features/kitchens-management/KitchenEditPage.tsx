import type { SyntheticEvent } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { BrandsAdministrationNav } from "@features/brands-management/BrandsAdministrationNav";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { ManagementStateBanner } from "@shared/ui/management-workspace";
import { textValue } from "@shared/ui/management-workspace-utils";
import type { KitchenWriteRequest } from "./api";
import type { KitchenEditState } from "./model";

export function KitchenEditPage({
  locale,
  scope,
  state = { kind: "disabled" },
  canManage = false,
  mutationKind = null,
  onUpdate,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: KitchenEditState;
  readonly canManage?: boolean;
  readonly mutationKind?: Exclude<KitchenEditState["kind"], "success"> | null;
  readonly onUpdate?: (request: KitchenWriteRequest) => Promise<void>;
}) {
  const ar = locale === "ar";
  const title = ar ? "تعديل المطبخ" : "Edit kitchen";

  return (
    <section
      aria-labelledby="kitchen-edit-title"
      className="management-record-page"
    >
      <BrandsAdministrationNav locale={locale} />
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "المطابخ", "تعديل المطبخ"]
            : ["Home", "Kitchens", "Edit kitchen"]
        }
        title={title}
      />
      <h1 id="kitchen-edit-title">{title}</h1>
      {state.kind !== "success" ? (
        <ManagementStateBanner
          kind={state.kind}
          labels={{
            empty: ar ? "المطبخ غير متاح" : "Kitchen unavailable",
            success: title,
          }}
          locale={locale}
        />
      ) : !canManage ? (
        <ManagementStateBanner
          kind="permission-limited"
          labels={{
            empty: ar ? "المطبخ غير متاح" : "Kitchen unavailable",
            success: title,
          }}
          locale={locale}
        />
      ) : (
        <>
          {mutationKind === null ? null : (
            <ManagementStateBanner
              kind={mutationKind}
              labels={{
                empty: ar ? "المطبخ غير متاح" : "Kitchen unavailable",
                success: title,
              }}
              locale={locale}
            />
          )}
          <form
            className="kitchen-edit-form management-record-card"
            onSubmit={(event: SyntheticEvent<HTMLFormElement>) => {
              event.preventDefault();
              const data = new FormData(event.currentTarget);
              const outletId = textValue(data, "outletId");
              void onUpdate?.({
                outletId: outletId === "" ? (scope.outlet?.id ?? "") : outletId,
                nameEn: textValue(data, "nameEn"),
                nameAr: textValue(data, "nameAr"),
                routingKey: textValue(data, "routingKey"),
                kitchenType: textValue(data, "kitchenType") || "BRAND_KITCHEN",
                capacityLevel:
                  Number(textValue(data, "capacityLevel") || "0") || null,
              });
            }}
          >
            <label>
              {ar ? "الفرع" : "Outlet"}
              <input
                defaultValue={state.kitchen.outletId}
                name="outletId"
                required
              />
            </label>
            <label>
              {ar ? "الاسم الإنجليزي" : "English name"}
              <input
                defaultValue={state.kitchen.nameEn}
                name="nameEn"
                required
              />
            </label>
            <label>
              {ar ? "الاسم العربي" : "Arabic name"}
              <input
                defaultValue={state.kitchen.nameAr}
                name="nameAr"
                required
              />
            </label>
            <label>
              {ar ? "دور التوجيه" : "Routing role"}
              <input
                defaultValue={state.kitchen.routingKey}
                name="routingKey"
                pattern="[A-Z0-9][A-Z0-9_]{0,49}"
                required
              />
            </label>
            <label>
              {ar ? "النوع" : "Type"}
              <select
                defaultValue={state.kitchen.kitchenType}
                name="kitchenType"
              >
                <option value="BRAND_KITCHEN">BRAND_KITCHEN</option>
                <option value="SHARED_KITCHEN">SHARED_KITCHEN</option>
                <option value="CLOUD_KITCHEN">CLOUD_KITCHEN</option>
                <option value="PREP_KITCHEN">PREP_KITCHEN</option>
              </select>
            </label>
            <label>
              {ar ? "السعة" : "Capacity"}
              <input
                defaultValue={String(state.kitchen.capacityLevel ?? "")}
                name="capacityLevel"
                type="number"
              />
            </label>
            <div className="management-record-actions kitchen-edit-actions">
              <SpaLink href="/brands/kitchens">
                {ar ? "إلغاء" : "Cancel"}
              </SpaLink>
              <button disabled={mutationKind === "submitting"} type="submit">
                {ar ? "حفظ التغييرات" : "Save changes"}
              </button>
            </div>
          </form>
        </>
      )}
    </section>
  );
}
