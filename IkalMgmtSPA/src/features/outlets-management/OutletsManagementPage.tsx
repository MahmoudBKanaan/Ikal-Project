import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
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
import type { OutletWriteRequest } from "./api";
import type { ManagedOutlet, OutletsManagementState } from "./model";
import { BrandsAdministrationNav } from "@features/brands-management/BrandsAdministrationNav";
import { CanonicalLocationFields } from "./CanonicalLocationFields";
import { outletGoogleMapsUrl } from "./outlet-map-url";

export function OutletsManagementPage({
  locale,
  scope,
  state = { kind: "disabled" },
  canManage = false,
  onCreate,
  onUpdate,
  onActivate,
  onDeactivate,
  onSaveHours,
  onCreateServiceArea,
  onDeleteServiceArea,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: OutletsManagementState;
  readonly canManage?: boolean;
  readonly onCreate?: (request: OutletWriteRequest) => Promise<void>;
  readonly onUpdate?: (
    id: string,
    request: OutletWriteRequest,
  ) => Promise<void>;
  readonly onActivate?: (id: string) => Promise<void>;
  readonly onDeactivate?: (id: string, reason: string) => Promise<void>;
  readonly onSaveHours?: (
    id: string,
    weekly: readonly {
      dayOfWeek: string;
      closed: boolean;
      openTime: string;
      closeTime: string;
    }[],
    exceptions: readonly {
      exceptionDate: string;
      closed: boolean;
      openTime: string;
      closeTime: string;
      reason: string;
    }[],
  ) => Promise<void>;
  readonly onCreateServiceArea?: (
    id: string,
    request: {
      nameEn: string;
      nameAr: string;
      cityId: string | null;
      neighborhoodId: string | null;
      areaType: "CITY" | "RADIUS" | "POLYGON";
      radiusKm: string | null;
      centerLatitude: string | null;
      centerLongitude: string | null;
      geoJson: string | null;
      deliveryFee: string;
      minimumOrderAmount: string;
    },
  ) => Promise<void>;
  readonly onDeleteServiceArea?: (
    outletId: string,
    areaId: string,
  ) => Promise<void>;
}) {
  const ar = locale === "ar";
  const search = useSearchQuery();
  const [editor, setEditor] = useState<ManagedOutlet | "create" | null>(null);
  const [lifecycle, setLifecycle] = useState<ManagedOutlet | null>(null);
  const [hoursFor, setHoursFor] = useState<ManagedOutlet | null>(null);
  const [areaFor, setAreaFor] = useState<ManagedOutlet | null>(null);
  const outlets =
    state.kind === "success"
      ? state.outlets.filter((outlet) =>
          search.matches([
            outlet.nameEn,
            outlet.nameAr,
            outlet.city,
            outlet.outletType,
          ]),
        )
      : [];
  const visible =
    state.kind === "success" && state.outlets.length > 0 && outlets.length === 0
      ? ({ kind: "filtered-empty" } as const)
      : state;
  void onDeleteServiceArea;
  return (
    <section aria-labelledby="outlets-title" className="management-record-page">
      <BrandsAdministrationNav locale={locale} />
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "الفروع"] : ["Home", "Outlets"]}
        title={ar ? "إدارة الفروع" : "Outlet Management"}
      />
      <h1 id="outlets-title">{ar ? "إدارة الفروع" : "Outlet Management"}</h1>
      <ManagementStateBanner
        kind={visible.kind}
        labels={{
          empty: ar ? "لا توجد فروع" : "No outlets",
          success: ar ? "الفروع" : "Outlets",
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
          {ar ? "إنشاء فرع" : "Create outlet"}
        </button>
      ) : null}
      {state.kind === "success" ? (
        <ul className="management-record-grid">
          {outlets.map((outlet) => (
            <li className="management-record-card" key={outlet.id}>
              <strong>{ar ? outlet.nameAr : outlet.nameEn}</strong>
              <p>
                {outlet.city ?? "—"} · {outlet.outletType} · {outlet.status}
                {outlet.defaultOutlet ? (ar ? " · افتراضي" : " · default") : ""}
              </p>
              <p>
                <strong>{ar ? "موقع الفرع" : "Branch Location"}: </strong>
                {outletGoogleMapsUrl(outlet) ? (
                  <a
                    href={outletGoogleMapsUrl(outlet) ?? undefined}
                    rel="noreferrer"
                    target="_blank"
                  >
                    {ar ? "عرض على خرائط Google" : "View on Google Maps"}
                  </a>
                ) : ar ? (
                  "غير محدد"
                ) : (
                  "Not set"
                )}
              </p>
              {canManage ? (
                <div className="management-record-actions">
                  <button
                    onClick={() => {
                      setEditor(outlet);
                    }}
                    type="button"
                  >
                    {ar ? "تعديل" : "Edit"}
                  </button>
                  <button
                    onClick={() => {
                      setHoursFor(outlet);
                    }}
                    type="button"
                  >
                    {ar ? "ساعات العمل" : "Hours"}
                  </button>
                  <button
                    onClick={() => {
                      setAreaFor(outlet);
                    }}
                    type="button"
                  >
                    {ar ? "منطقة الخدمة" : "Service area"}
                  </button>
                  {outlet.status === "ACTIVE" ? (
                    <button
                      onClick={() => {
                        setLifecycle(outlet);
                      }}
                      type="button"
                    >
                      {ar ? "تعطيل" : "Deactivate"}
                    </button>
                  ) : (
                    <button
                      onClick={() => void onActivate?.(outlet.id)}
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
            const submittedBrandId = textValue(data, "brandId");
            const request: OutletWriteRequest = {
              brandId:
                submittedBrandId !== ""
                  ? submittedBrandId
                  : (scope.brand?.id ?? ""),
              legalEntityId: optionalText(data, "legalEntityId"),
              nameEn: textValue(data, "nameEn"),
              nameAr: textValue(data, "nameAr"),
              outletType: textValue(data, "outletType") || "PHYSICAL_BRANCH",
              city: null,
              cityId: optionalText(data, "cityId"),
              neighborhoodId: optionalText(data, "neighborhoodId"),
              addressEn: optionalText(data, "addressEn"),
              addressAr: optionalText(data, "addressAr"),
              latitude: optionalText(data, "latitude"),
              longitude: optionalText(data, "longitude"),
              defaultOutlet: data.get("defaultOutlet") === "on",
            };
            if (editor === "create") void onCreate?.(request);
            else void onUpdate?.(editor.id, request);
            setEditor(null);
          }}
          title={
            editor === "create"
              ? ar
                ? "إنشاء فرع"
                : "Create outlet"
              : ar
                ? "تعديل الفرع"
                : "Edit outlet"
          }
        >
          <label>
            {ar ? "العلامة" : "Brand"}
            <input
              defaultValue={
                editor === "create" ? (scope.brand?.id ?? "") : editor.brandId
              }
              name="brandId"
              required
            />
          </label>
          <label>
            {ar ? "الكيان القانوني" : "Legal entity"}
            <input
              defaultValue={
                editor === "create"
                  ? (scope.legalEntity?.id ?? "")
                  : (editor.legalEntityId ?? "")
              }
              name="legalEntityId"
            />
          </label>
          <label>
            English name
            <input
              defaultValue={editor === "create" ? "" : editor.nameEn}
              name="nameEn"
              required
            />
          </label>
          <label>
            الاسم العربي
            <input
              defaultValue={editor === "create" ? "" : editor.nameAr}
              name="nameAr"
              required
            />
          </label>
          <label>
            {ar ? "النوع" : "Type"}
            <select
              defaultValue={
                editor === "create" ? "PHYSICAL_BRANCH" : editor.outletType
              }
              name="outletType"
            >
              <option value="PHYSICAL_BRANCH">PHYSICAL_BRANCH</option>
              <option value="DRIVE_THROUGH">DRIVE_THROUGH</option>
              <option value="PICKUP_POINT">PICKUP_POINT</option>
              <option value="CLOUD_KITCHEN">CLOUD_KITCHEN</option>
            </select>
          </label>
          <CanonicalLocationFields
            initialCityId={editor === "create" ? "" : (editor.cityId ?? "")}
            initialNeighborhoodId={
              editor === "create" ? "" : (editor.neighborhoodId ?? "")
            }
            locale={locale}
          />
          <label>
            Address EN
            <input
              defaultValue={editor === "create" ? "" : (editor.addressEn ?? "")}
              name="addressEn"
            />
          </label>
          <label>
            العنوان العربي
            <input
              defaultValue={editor === "create" ? "" : (editor.addressAr ?? "")}
              name="addressAr"
            />
          </label>
          <fieldset>
            <legend>{ar ? "موقع الفرع" : "Branch Location"}</legend>
            {editor !== "create" && outletGoogleMapsUrl(editor) ? (
              <a
                href={outletGoogleMapsUrl(editor) ?? undefined}
                rel="noreferrer"
                target="_blank"
              >
                {ar
                  ? "عرض الموقع الحالي على خرائط Google"
                  : "View current location on Google Maps"}
              </a>
            ) : null}
            <label>
              {ar ? "خط العرض" : "Latitude"}
              <input
                defaultValue={
                  editor === "create" ? "" : (editor.latitude ?? "")
                }
                max="90"
                min="-90"
                name="latitude"
                required
                step="0.000001"
                type="number"
              />
            </label>
            <label>
              {ar ? "خط الطول" : "Longitude"}
              <input
                defaultValue={
                  editor === "create" ? "" : (editor.longitude ?? "")
                }
                max="180"
                min="-180"
                name="longitude"
                required
                step="0.000001"
                type="number"
              />
            </label>
          </fieldset>
          <label>
            <input
              defaultChecked={editor !== "create" && editor.defaultOutlet}
              name="defaultOutlet"
              type="checkbox"
            />
            {ar ? "الفرع الافتراضي" : "Default outlet"}
          </label>
        </ManagementFormDialog>
      )}
      {hoursFor === null ? null : (
        <ManagementFormDialog
          locale={locale}
          onCancel={() => {
            setHoursFor(null);
          }}
          onSubmit={(data) => {
            const days = [
              "MONDAY",
              "TUESDAY",
              "WEDNESDAY",
              "THURSDAY",
              "FRIDAY",
              "SATURDAY",
              "SUNDAY",
            ];
            void onSaveHours?.(
              hoursFor.id,
              days.map((day) => ({
                dayOfWeek: day,
                closed: data.get(`${day}-closed`) === "on",
                openTime: textValue(data, `${day}-open`) || "09:00:00",
                closeTime: textValue(data, `${day}-close`) || "23:00:00",
              })),
              textValue(data, "exceptionDate")
                ? [
                    {
                      exceptionDate: textValue(data, "exceptionDate"),
                      closed: data.get("exceptionClosed") === "on",
                      openTime: textValue(data, "exceptionOpen") || "09:00",
                      closeTime: textValue(data, "exceptionClose") || "23:00",
                      reason: textValue(data, "exceptionReason"),
                    },
                  ]
                : [],
            );
            setHoursFor(null);
          }}
          title={ar ? "ساعات العمل" : "Operating hours"}
        >
          <p>
            {ar
              ? "جميع الأوقات بتوقيت آسيا/الرياض."
              : "All times use Asia/Riyadh."}
          </p>
          {[
            "MONDAY",
            "TUESDAY",
            "WEDNESDAY",
            "THURSDAY",
            "FRIDAY",
            "SATURDAY",
            "SUNDAY",
          ].map((day) => (
            <fieldset key={day}>
              <legend>{day}</legend>
              <label>
                <input name={`${day}-closed`} type="checkbox" />
                {ar ? "مغلق" : "Closed"}
              </label>
              <label>
                {ar ? "يفتح" : "Open"}
                <input
                  defaultValue="09:00:00"
                  name={`${day}-open`}
                  type="time"
                />
              </label>
              <label>
                {ar ? "يغلق" : "Close"}
                <input
                  defaultValue="23:00:00"
                  name={`${day}-close`}
                  type="time"
                />
              </label>
            </fieldset>
          ))}
          <fieldset>
            <legend>{ar ? "استثناء بتاريخ" : "Dated exception"}</legend>
            <label>
              {ar ? "التاريخ" : "Date"}
              <input name="exceptionDate" type="date" />
            </label>
            <label>
              <input name="exceptionClosed" type="checkbox" />
              {ar ? "مغلق" : "Closed"}
            </label>
            <label>
              {ar ? "يفتح" : "Open"}
              <input name="exceptionOpen" type="time" />
            </label>
            <label>
              {ar ? "يغلق" : "Close"}
              <input name="exceptionClose" type="time" />
            </label>
            <label>
              {ar ? "السبب" : "Reason"}
              <input name="exceptionReason" />
            </label>
          </fieldset>
        </ManagementFormDialog>
      )}
      {areaFor === null ? null : (
        <ManagementFormDialog
          locale={locale}
          onCancel={() => {
            setAreaFor(null);
          }}
          onSubmit={(data) => {
            void onCreateServiceArea?.(areaFor.id, {
              nameEn: textValue(data, "nameEn"),
              nameAr: textValue(data, "nameAr"),
              cityId: optionalText(data, "cityId"),
              neighborhoodId: optionalText(data, "neighborhoodId"),
              areaType: (textValue(data, "areaType") || "CITY") as
                "CITY" | "RADIUS" | "POLYGON",
              radiusKm: optionalText(data, "radiusKm"),
              centerLatitude: optionalText(data, "centerLatitude"),
              centerLongitude: optionalText(data, "centerLongitude"),
              geoJson: optionalText(data, "geoJson"),
              deliveryFee: textValue(data, "deliveryFee") || "0.00",
              minimumOrderAmount:
                textValue(data, "minimumOrderAmount") || "0.00",
            });
            setAreaFor(null);
          }}
          title={ar ? "إضافة منطقة خدمة" : "Add service area"}
        >
          <label>
            English name
            <input name="nameEn" required />
          </label>
          <label>
            الاسم العربي
            <input name="nameAr" required />
          </label>
          <CanonicalLocationFields locale={locale} neighborhoodRequired />
          <label>
            {ar ? "نوع التغطية" : "Coverage type"}
            <select name="areaType">
              <option value="CITY">CITY</option>
              <option value="RADIUS">RADIUS</option>
              <option value="POLYGON">POLYGON</option>
            </select>
          </label>
          <label>
            {ar ? "نصف القطر (كم)" : "Radius (km)"}
            <input min="0.001" name="radiusKm" step="0.001" type="number" />
          </label>
          <label>
            {ar ? "خط عرض المركز" : "Center latitude"}
            <input name="centerLatitude" step="0.000001" type="number" />
          </label>
          <label>
            {ar ? "خط طول المركز" : "Center longitude"}
            <input name="centerLongitude" step="0.000001" type="number" />
          </label>
          <label>
            GeoJSON
            <textarea name="geoJson" />
          </label>
          <label>
            {ar ? "رسوم التوصيل (ر.س)" : "Delivery fee (SAR)"}
            <input
              defaultValue="0.00"
              min="0"
              name="deliveryFee"
              step="0.01"
              type="number"
            />
          </label>
          <label>
            {ar ? "الحد الأدنى (ر.س)" : "Minimum order (SAR)"}
            <input
              defaultValue="0.00"
              min="0"
              name="minimumOrderAmount"
              step="0.01"
              type="number"
            />
          </label>
        </ManagementFormDialog>
      )}
      {lifecycle === null ? null : (
        <LifecycleConfirmDialog
          consequence={
            ar
              ? "تعطيل الفرع يوقف الطلبات الجديدة ويحفظ السجلات التاريخية."
              : "Deactivating an outlet stops new orders and preserves historical records."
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
          title={ar ? "تعطيل الفرع" : "Deactivate outlet"}
        />
      )}
    </section>
  );
}
