import { useState, type SyntheticEvent } from "react";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { formatMoney } from "@shared/api/adapters/money";
import type { DeliveryBoardState, DeliveryZoneViewModel } from "./model";

type SaveZone = (
  request: Record<string, unknown>,
  id?: string,
) => Promise<void>;

export function DeliveryZonesPage({
  locale,
  state,
  canManage = false,
  mutationFailed = false,
  outletId,
  onSave,
  onRetry,
}: {
  readonly locale: "ar" | "en";
  readonly state: DeliveryBoardState;
  readonly canManage?: boolean;
  readonly mutationFailed?: boolean;
  readonly outletId?: string;
  readonly onSave?: SaveZone;
  readonly onRetry?: () => void;
}) {
  const ar = locale === "ar";
  const zones = state.kind === "success" ? state.board.zones : [];
  const [createExpanded, setCreateExpanded] = useState(false);
  const canCreate = canManage && onSave !== undefined;
  return (
    <section
      aria-labelledby="delivery-zones-title"
      className="delivery-zones-page"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التوصيل", "المناطق"]
            : ["Home", "Delivery", "Zones"]
        }
        title={ar ? "مناطق التوصيل" : "Delivery zones"}
      />
      <header className="delivery-zones-header">
        <div>
          <h1 id="delivery-zones-title">
            {ar ? "مناطق التوصيل" : "Delivery Zones"}
          </h1>
          <SpaLink className="delivery-zones-back-link" href="/delivery">
            {ar ? "العودة إلى لوحة التوصيل" : "Back to Delivery Board"}
          </SpaLink>
        </div>
        {canCreate ? (
          <button
            aria-controls="delivery-zone-create-card"
            aria-expanded={createExpanded}
            className="delivery-zone-create-toggle"
            onClick={() => {
              setCreateExpanded((expanded) => !expanded);
            }}
            type="button"
          >
            <span aria-hidden="true">{createExpanded ? "−" : "+"}</span>
            {createExpanded
              ? ar
                ? "إغلاق النموذج"
                : "Close Form"
              : ar
                ? "إنشاء منطقة جديدة"
                : "Create New Zone"}
          </button>
        ) : null}
      </header>

      {mutationFailed ? (
        <p className="delivery-zone-mutation-error" role="alert">
          {ar
            ? "تعذر حفظ المنطقة. راجع البيانات وحاول مرة أخرى."
            : "The zone could not be saved. Check the information and try again."}
        </p>
      ) : null}

      {canCreate && createExpanded ? (
        <ZoneForm
          ar={ar}
          formId="delivery-zone-create-card"
          {...(outletId === undefined ? {} : { outletId })}
          onCancel={() => {
            setCreateExpanded(false);
          }}
          onSave={onSave}
        />
      ) : null}

      {state.kind !== "success" ? (
        <div aria-live="polite">
          <p
            role={
              state.kind === "loading" || state.kind === "submitting"
                ? "status"
                : "alert"
            }
          >
            {zoneStateMessage(state.kind, ar)}
          </p>
          {retryable(state.kind) && onRetry !== undefined ? (
            <button onClick={onRetry} type="button">
              {ar ? "إعادة المحاولة" : "Try again"}
            </button>
          ) : null}
        </div>
      ) : (
        <ul className="delivery-zone-list">
          {zones.map((zone) => (
            <li key={zone.id}>
              <ZoneCard
                ar={ar}
                canManage={canManage}
                locale={locale}
                zone={zone}
                {...(onSave === undefined ? {} : { onSave })}
              />
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function ZoneForm({
  ar,
  formId,
  outletId,
  zone,
  onCancel,
  onSave,
}: {
  readonly ar: boolean;
  readonly formId: string;
  readonly outletId?: string;
  readonly zone?: DeliveryZoneViewModel;
  readonly onCancel: () => void;
  readonly onSave: SaveZone;
}) {
  const editing = zone !== undefined;
  const initialGeometry = zone?.geometryType ?? "RADIUS";
  const [geometryType, setGeometryType] = useState<"RADIUS" | "POLYGON">(
    initialGeometry,
  );
  const titleId = `${formId}-title`;
  const effectiveOutletId = outletId ?? zone?.outletId;
  return (
    <form
      aria-labelledby={titleId}
      className={
        editing ? "delivery-zone-edit-card" : "delivery-zone-create-card"
      }
      id={formId}
      onSubmit={(event: SyntheticEvent<HTMLFormElement>) => {
        event.preventDefault();
        const data = new FormData(event.currentTarget);
        const selectedGeometry = field(data, "geometryType");
        const request: Record<string, unknown> = {
          outletId: field(data, "outletId"),
          code: field(data, "code"),
          nameEn: field(data, "nameEn"),
          nameAr: field(data, "nameAr"),
          geometryType: selectedGeometry,
          deliveryFee: field(data, "deliveryFee") || "0.0000",
          minimumOrder: field(data, "minimumOrder") || "0.0000",
          estimatedMinutes: Number(field(data, "estimatedMinutes") || "20"),
          currency: zone?.currency ?? "SAR",
          status: field(data, "status") || "ACTIVE",
        };
        if (selectedGeometry === "POLYGON") {
          request["geoJson"] = field(data, "geoJson");
        } else {
          addOptionalNumber(request, data, "centerLatitude");
          addOptionalNumber(request, data, "centerLongitude");
          addOptionalNumber(request, data, "radiusKm");
        }
        if (zone === undefined) void onSave(request);
        else void onSave(request, zone.id);
      }}
    >
      <div className="delivery-zone-create-heading">
        <h2 id={titleId}>
          {editing
            ? ar
              ? `تعديل ${zone.nameAr}`
              : `Edit ${zone.nameEn}`
            : ar
              ? "إنشاء منطقة توصيل"
              : "Create Delivery Zone"}
        </h2>
        <p>
          {editing
            ? ar
              ? "حدّث بيانات الخدمة ثم احفظ التغييرات."
              : "Update the service-area information, then save your changes."
            : ar
              ? "أدخل نطاق الخدمة ورسوم التوصيل لهذه المنطقة."
              : "Define the service area and delivery terms for this zone."}
        </p>
      </div>
      {effectiveOutletId !== undefined ? (
        <input name="outletId" type="hidden" value={effectiveOutletId} />
      ) : (
        <input
          aria-label={ar ? "معرّف الفرع" : "Outlet ID"}
          name="outletId"
          placeholder={ar ? "معرّف الفرع" : "Outlet ID"}
          required
        />
      )}
      <div className="delivery-zone-form-grid">
        <input
          aria-label={ar ? "رمز المنطقة" : "Zone code"}
          defaultValue={zone?.code ?? ""}
          name="code"
          placeholder={ar ? "رمز المنطقة" : "Zone code"}
          required
        />
        <input
          aria-label={ar ? "الاسم بالإنجليزية" : "English name"}
          defaultValue={zone?.nameEn ?? ""}
          name="nameEn"
          placeholder={ar ? "الاسم بالإنجليزية" : "English name"}
          required
        />
        <input
          aria-label={ar ? "الاسم بالعربية" : "Arabic name"}
          defaultValue={zone?.nameAr ?? ""}
          dir="rtl"
          name="nameAr"
          placeholder={ar ? "الاسم بالعربية" : "Arabic name"}
          required
        />
        <select
          aria-label={ar ? "نوع النطاق" : "Geometry type"}
          name="geometryType"
          onChange={(event) => {
            setGeometryType(event.currentTarget.value as "RADIUS" | "POLYGON");
          }}
          value={geometryType}
        >
          <option value="RADIUS">{ar ? "نطاق دائري" : "Radius"}</option>
          <option value="POLYGON">{ar ? "نطاق مضلع" : "Polygon"}</option>
        </select>
        {geometryType === "RADIUS" ? (
          <>
            <input
              aria-label={ar ? "خط العرض" : "Latitude"}
              defaultValue={zone?.centerLatitude ?? ""}
              inputMode="decimal"
              name="centerLatitude"
              placeholder={ar ? "خط العرض" : "Latitude"}
            />
            <input
              aria-label={ar ? "خط الطول" : "Longitude"}
              defaultValue={zone?.centerLongitude ?? ""}
              inputMode="decimal"
              name="centerLongitude"
              placeholder={ar ? "خط الطول" : "Longitude"}
            />
            <input
              aria-label={ar ? "نصف القطر بالكيلومتر" : "Radius in km"}
              defaultValue={zone?.radiusKm ?? ""}
              inputMode="decimal"
              name="radiusKm"
              placeholder={ar ? "نصف القطر (كم)" : "Radius (km)"}
            />
          </>
        ) : (
          <textarea
            aria-label={ar ? "حدود المنطقة GeoJSON" : "Zone boundary GeoJSON"}
            className="delivery-zone-geojson-field"
            defaultValue={zone?.geoJson ?? ""}
            name="geoJson"
            placeholder={
              ar
                ? "ألصق حدود المنطقة بصيغة GeoJSON"
                : "Paste the zone GeoJSON boundary"
            }
            required
            rows={5}
          />
        )}
        <input
          aria-label={ar ? "رسوم التوصيل" : "Delivery fee"}
          defaultValue={zone?.deliveryFee ?? ""}
          inputMode="decimal"
          name="deliveryFee"
          placeholder={ar ? "رسوم التوصيل" : "Delivery fee"}
        />
        <input
          aria-label={ar ? "الحد الأدنى للطلب" : "Minimum order"}
          defaultValue={zone?.minimumOrder ?? ""}
          inputMode="decimal"
          name="minimumOrder"
          placeholder={ar ? "الحد الأدنى للطلب" : "Minimum order"}
        />
        <input
          aria-label={ar ? "الوقت المتوقع بالدقائق" : "Estimated minutes"}
          defaultValue={zone?.estimatedMinutes ?? ""}
          min="1"
          name="estimatedMinutes"
          placeholder={ar ? "الوقت المتوقع (دقيقة)" : "Estimated minutes"}
          type="number"
        />
        <select
          aria-label={ar ? "حالة المنطقة" : "Zone status"}
          defaultValue={zone?.status ?? "ACTIVE"}
          name="status"
        >
          <option value="ACTIVE">{ar ? "نشطة" : "Active"}</option>
          <option value="INACTIVE">{ar ? "غير نشطة" : "Inactive"}</option>
        </select>
      </div>
      <div className="delivery-zone-form-actions">
        <button
          className="delivery-zone-cancel-button"
          onClick={onCancel}
          type="button"
        >
          {ar ? "إلغاء" : "Cancel"}
        </button>
        <button className="delivery-zone-save-button" type="submit">
          {editing
            ? ar
              ? "حفظ التغييرات"
              : "Save changes"
            : ar
              ? "حفظ المنطقة"
              : "Save Zone"}
        </button>
      </div>
    </form>
  );
}

function ZoneCard({
  ar,
  locale,
  zone,
  canManage,
  onSave,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly zone: DeliveryZoneViewModel;
  readonly canManage: boolean;
  readonly onSave?: SaveZone;
}) {
  const [editExpanded, setEditExpanded] = useState(false);
  const editId = `delivery-zone-edit-${zone.id}`;
  const canEdit = canManage && onSave !== undefined;
  return (
    <article
      aria-label={ar ? zone.nameAr : zone.nameEn}
      className="delivery-zone-card"
    >
      <header className="delivery-zone-card-header">
        <div className="delivery-zone-card-title">
          <span>{zone.code ?? (ar ? "بدون رمز" : "No code")}</span>
          <h2>{ar ? zone.nameAr : zone.nameEn}</h2>
        </div>
        <div className="delivery-zone-card-actions">
          <span className="delivery-zone-status" data-status={zone.status}>
            {zone.status === "ACTIVE"
              ? ar
                ? "نشطة"
                : "Active"
              : ar
                ? "غير نشطة"
                : "Inactive"}
          </span>
          {canEdit ? (
            <button
              aria-controls={editId}
              aria-expanded={editExpanded}
              className="delivery-zone-edit-toggle"
              onClick={() => {
                setEditExpanded((expanded) => !expanded);
              }}
              type="button"
            >
              <span aria-hidden="true">✎</span>
              {editExpanded
                ? ar
                  ? "إغلاق التعديل"
                  : "Close editor"
                : ar
                  ? "تعديل المنطقة"
                  : "Edit Zone"}
            </button>
          ) : null}
        </div>
      </header>
      <dl className="delivery-zone-meta">
        <div>
          <dt>{ar ? "الهندسة" : "Geometry"}</dt>
          <dd>
            {zone.geometryType === "RADIUS"
              ? ar
                ? "نطاق دائري"
                : "Radius"
              : zone.geometryType === "POLYGON"
                ? ar
                  ? "نطاق مضلع"
                  : "Polygon"
                : "—"}
          </dd>
        </div>
        <div>
          <dt>{ar ? "المركز" : "Centre"}</dt>
          <dd>
            <bdi>
              {zone.centerLatitude && zone.centerLongitude
                ? `${zone.centerLatitude}, ${zone.centerLongitude}`
                : "—"}
            </bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "الرسوم" : "Fee"}</dt>
          <dd>
            <bdi>
              {formatMoney(
                { amount: zone.deliveryFee, currency: zone.currency },
                locale,
              )}
            </bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "الحد الأدنى" : "Minimum order"}</dt>
          <dd>
            <bdi>
              {formatMoney(
                { amount: zone.minimumOrder, currency: zone.currency },
                locale,
              )}
            </bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "نصف القطر" : "Radius"}</dt>
          <dd>
            <bdi>{zone.radiusKm ? `${zone.radiusKm} km` : "—"}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "الوقت المتوقع" : "Estimate"}</dt>
          <dd>
            {zone.estimatedMinutes} {ar ? "دقيقة" : "min"}
          </dd>
        </div>
      </dl>
      {canEdit && editExpanded ? (
        <ZoneForm
          ar={ar}
          formId={editId}
          onCancel={() => {
            setEditExpanded(false);
          }}
          onSave={onSave}
          zone={zone}
        />
      ) : null}
    </article>
  );
}

function zoneStateMessage(
  kind: Exclude<DeliveryBoardState["kind"], "success">,
  ar: boolean,
): string {
  if (kind === "loading" || kind === "submitting")
    return ar ? "جارٍ تحميل المناطق" : "Loading zones";
  if (kind === "empty") return ar ? "لا توجد مناطق توصيل" : "No delivery zones";
  if (kind === "permission-limited")
    return ar
      ? "لا تملك صلاحية عرض المناطق"
      : "Delivery permission is required";
  return ar ? "تعذر تحميل مناطق التوصيل" : "Delivery zones could not be loaded";
}

function retryable(kind: DeliveryBoardState["kind"]): boolean {
  return ["integration-error", "offline", "rate-limited", "conflict"].includes(
    kind,
  );
}

function field(data: FormData, name: string): string {
  const value = data.get(name);
  return typeof value === "string" ? value.trim() : "";
}

function addOptionalNumber(
  request: Record<string, unknown>,
  data: FormData,
  name: string,
): void {
  const value = field(data, name);
  if (value !== "") request[name] = Number(value);
}
