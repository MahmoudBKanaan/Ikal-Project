import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import {
  LifecycleConfirmDialog,
  ManagementFormDialog,
  ManagementStateBanner,
} from "@shared/ui/management-workspace";
import {
  textValue,
  useSearchQuery,
} from "@shared/ui/management-workspace-utils";
import type { KitchenWriteRequest } from "./api";
import type { KitchensManagementState, ManagedKitchen } from "./model";
import { BrandsAdministrationNav } from "@features/brands-management/BrandsAdministrationNav";

export function KitchensManagementPage({
  locale,
  scope,
  state = { kind: "disabled" },
  canManage = false,
  onCreate,
  onActivate,
  onDeactivate,
  onCreateStation,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: KitchensManagementState;
  readonly canManage?: boolean;
  readonly onCreate?: (request: KitchenWriteRequest) => Promise<void>;
  readonly onActivate?: (id: string) => Promise<void>;
  readonly onDeactivate?: (id: string, reason: string) => Promise<void>;
  readonly onCreateStation?: (
    kitchenId: string,
    request: { nameEn: string; nameAr: string; sortOrder: number },
  ) => Promise<void>;
}) {
  const ar = locale === "ar";
  const search = useSearchQuery();
  const [editor, setEditor] = useState<"create" | null>(null);
  const [lifecycle, setLifecycle] = useState<ManagedKitchen | null>(null);
  const [stationFor, setStationFor] = useState<ManagedKitchen | null>(null);
  const kitchens =
    state.kind === "success"
      ? state.kitchens.filter((kitchen) =>
          search.matches([
            kitchen.nameEn,
            kitchen.nameAr,
            kitchen.routingKey,
            kitchen.kitchenType,
          ]),
        )
      : [];
  const visible =
    state.kind === "success" &&
    state.kitchens.length > 0 &&
    kitchens.length === 0
      ? ({ kind: "filtered-empty" } as const)
      : state;
  return (
    <section
      aria-labelledby="kitchens-title"
      className="management-record-page"
    >
      <BrandsAdministrationNav locale={locale} />
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "المطابخ"] : ["Home", "Kitchens"]}
        title={ar ? "إدارة المطابخ" : "Kitchen Management"}
      />
      <h1 id="kitchens-title">{ar ? "إدارة المطابخ" : "Kitchen Management"}</h1>
      <ManagementStateBanner
        kind={visible.kind}
        labels={{
          empty: ar ? "لا توجد مطابخ" : "No kitchens",
          success: ar ? "المطابخ" : "Kitchens",
        }}
        locale={locale}
      />
      <label className="md-search-control">
        <span className="visually-hidden">{ar ? "بحث" : "Search"}</span>
        <input
          aria-label={ar ? "بحث" : "Search"}
          onChange={(event) => {
            search.setQuery(event.target.value);
          }}
          placeholder={ar ? "بحث" : "Search"}
          type="search"
          value={search.query}
        />
      </label>
      {canManage ? (
        <button
          onClick={() => {
            setEditor("create");
          }}
          type="button"
        >
          {ar ? "إنشاء مطبخ" : "Create kitchen"}
        </button>
      ) : null}
      {state.kind === "success" ? (
        <ul className="management-record-grid">
          {kitchens.map((kitchen) => (
            <li className="management-record-card" key={kitchen.id}>
              <strong>{ar ? kitchen.nameAr : kitchen.nameEn}</strong>
              <p>
                {kitchen.routingKey} · {kitchen.kitchenType} · {kitchen.status}
                {kitchen.capacityLevel === null
                  ? ""
                  : ` · ${String(kitchen.capacityLevel)}`}
              </p>
              {canManage ? (
                <div className="management-record-actions">
                  <SpaLink href={`/brands/kitchens/${kitchen.id}/edit`}>
                    {ar ? "تعديل" : "Edit"}
                  </SpaLink>
                  <button
                    onClick={() => {
                      setStationFor(kitchen);
                    }}
                    type="button"
                  >
                    {ar ? "محطة" : "Station"}
                  </button>
                  {kitchen.status === "ACTIVE" ? (
                    <button
                      onClick={() => {
                        setLifecycle(kitchen);
                      }}
                      type="button"
                    >
                      {ar ? "تعطيل" : "Deactivate"}
                    </button>
                  ) : (
                    <button
                      onClick={() => void onActivate?.(kitchen.id)}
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
      ) : null}
      {editor === null ? null : (
        <ManagementFormDialog
          locale={locale}
          onCancel={() => {
            setEditor(null);
          }}
          onSubmit={(data) => {
            const submittedOutletId = textValue(data, "outletId");
            const submittedKitchenType = textValue(data, "kitchenType");
            const request: KitchenWriteRequest = {
              outletId:
                submittedOutletId !== ""
                  ? submittedOutletId
                  : (scope.outlet?.id ?? ""),
              nameEn: textValue(data, "nameEn"),
              nameAr: textValue(data, "nameAr"),
              routingKey: textValue(data, "routingKey"),
              kitchenType:
                submittedKitchenType !== ""
                  ? submittedKitchenType
                  : "BRAND_KITCHEN",
              capacityLevel:
                Number(textValue(data, "capacityLevel") || "0") || null,
            };
            void onCreate?.(request);
            setEditor(null);
          }}
          title={ar ? "إنشاء مطبخ" : "Create kitchen"}
        >
          <label>
            {ar ? "الفرع" : "Outlet"}
            <input
              defaultValue={scope.outlet?.id ?? ""}
              name="outletId"
              required
            />
          </label>
          <label>
            English name
            <input defaultValue="" name="nameEn" required />
          </label>
          <label>
            الاسم العربي
            <input defaultValue="" name="nameAr" required />
          </label>
          <label>
            {ar ? "دور التوجيه" : "Routing role"}
            <input
              defaultValue="GENERAL"
              name="routingKey"
              pattern="[A-Z0-9][A-Z0-9_]{0,49}"
              required
            />
          </label>
          <label>
            {ar ? "النوع" : "Type"}
            <select defaultValue={"BRAND_KITCHEN"} name="kitchenType">
              <option value="BRAND_KITCHEN">BRAND_KITCHEN</option>
              <option value="SHARED_KITCHEN">SHARED_KITCHEN</option>
              <option value="CLOUD_KITCHEN">CLOUD_KITCHEN</option>
              <option value="PREP_KITCHEN">PREP_KITCHEN</option>
            </select>
          </label>
          <label>
            {ar ? "السعة" : "Capacity"}
            <input defaultValue="" name="capacityLevel" type="number" />
          </label>
        </ManagementFormDialog>
      )}
      {stationFor === null ? null : (
        <ManagementFormDialog
          locale={locale}
          onCancel={() => {
            setStationFor(null);
          }}
          onSubmit={(data) => {
            void onCreateStation?.(stationFor.id, {
              nameEn: textValue(data, "nameEn"),
              nameAr: textValue(data, "nameAr"),
              sortOrder: Number(textValue(data, "sortOrder") || "0"),
            });
            setStationFor(null);
          }}
          title={ar ? "إضافة محطة" : "Add station"}
        >
          <label>
            English name
            <input name="nameEn" required />
          </label>
          <label>
            الاسم العربي
            <input name="nameAr" required />
          </label>
          <label>
            {ar ? "الترتيب" : "Sort order"}
            <input defaultValue="0" name="sortOrder" type="number" />
          </label>
        </ManagementFormDialog>
      )}
      {lifecycle === null ? null : (
        <LifecycleConfirmDialog
          consequence={
            ar
              ? "تعطيل المطبخ يوقف التوجيه الجديد ويحفظ السجلات التاريخية."
              : "Deactivating a kitchen stops new routing and preserves historical records."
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
          title={ar ? "تعطيل المطبخ" : "Deactivate kitchen"}
        />
      )}
    </section>
  );
}
