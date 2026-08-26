import type { SyntheticEvent } from "react";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { formatMoney } from "@shared/api/adapters/money";
import type { DeliveryBoardState, DeliveryZoneViewModel } from "./model";

export function DeliveryZonesPage({
  locale,
  state,
  canManage = false,
  outletId,
  onSave,
  onRetry,
}: {
  readonly locale: "ar" | "en";
  readonly state: DeliveryBoardState;
  readonly canManage?: boolean;
  readonly outletId?: string;
  readonly onSave?: (request: Record<string, unknown>) => Promise<void>;
  readonly onRetry?: () => void;
}) {
  const ar = locale === "ar";
  const zones = state.kind === "success" ? state.board.zones : [];
  return (
    <section aria-labelledby="delivery-zones-title">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التوصيل", "المناطق"]
            : ["Home", "Delivery", "Zones"]
        }
        title={ar ? "مناطق التوصيل" : "Delivery zones"}
      />
      <h1 id="delivery-zones-title">
        {ar ? "مناطق التوصيل" : "Delivery zones"}
      </h1>
      <p>
        <SpaLink href="/delivery">
          {ar ? "لوحة التوصيل" : "Delivery board"}
        </SpaLink>
      </p>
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
        <ul>
          {zones.map((zone) => (
            <li key={zone.id}>
              <ZoneCard ar={ar} locale={locale} zone={zone} />
            </li>
          ))}
        </ul>
      )}
      {canManage && onSave !== undefined ? (
        <form
          onSubmit={(event: SyntheticEvent<HTMLFormElement>) => {
            event.preventDefault();
            const data = new FormData(event.currentTarget);
            void onSave({
              outletId: field(data, "outletId"),
              code: field(data, "code"),
              nameEn: field(data, "nameEn"),
              nameAr: field(data, "nameAr"),
              geometryType: field(data, "geometryType") || "RADIUS",
              centerLatitude: field(data, "centerLatitude"),
              centerLongitude: field(data, "centerLongitude"),
              radiusKm: field(data, "radiusKm"),
              deliveryFee: field(data, "deliveryFee") || "0.0000",
              minimumOrder: field(data, "minimumOrder") || "0.0000",
              estimatedMinutes: Number(field(data, "estimatedMinutes") || "20"),
              currency: "SAR",
              status: field(data, "status") || "ACTIVE",
            });
          }}
        >
          <fieldset>
            <legend>{ar ? "منطقة جديدة" : "New zone"}</legend>
            <label>
              Outlet ID
              <input defaultValue={outletId ?? ""} name="outletId" required />
            </label>
            <label>
              Code
              <input name="code" required />
            </label>
            <label>
              English name
              <input name="nameEn" required />
            </label>
            <label>
              Arabic name
              <input name="nameAr" required />
            </label>
            <label>
              Geometry
              <select defaultValue="RADIUS" name="geometryType">
                <option value="RADIUS">RADIUS</option>
                <option value="POLYGON">POLYGON</option>
              </select>
            </label>
            <label>
              Latitude
              <input name="centerLatitude" />
            </label>
            <label>
              Longitude
              <input name="centerLongitude" />
            </label>
            <label>
              Radius km
              <input name="radiusKm" />
            </label>
            <label>
              Fee
              <input defaultValue="0.0000" name="deliveryFee" />
            </label>
            <label>
              Minimum
              <input defaultValue="0.0000" name="minimumOrder" />
            </label>
            <label>
              Minutes
              <input defaultValue="20" name="estimatedMinutes" type="number" />
            </label>
            <label>
              Status
              <select defaultValue="ACTIVE" name="status">
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
              </select>
            </label>
            <button type="submit">{ar ? "حفظ المنطقة" : "Save zone"}</button>
          </fieldset>
        </form>
      ) : null}
    </section>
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

function ZoneCard({
  ar,
  locale,
  zone,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly zone: DeliveryZoneViewModel;
}) {
  return (
    <article>
      <h2>{ar ? zone.nameAr : zone.nameEn}</h2>
      <dl>
        <div>
          <dt>{ar ? "الهندسة" : "Geometry"}</dt>
          <dd>{zone.geometryType ?? "—"}</dd>
        </div>
        <div>
          <dt>{ar ? "الحالة" : "Status"}</dt>
          <dd>{zone.status}</dd>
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
          <dt>{ar ? "الوقت المتوقع" : "Estimate"}</dt>
          <dd>
            {zone.estimatedMinutes} {ar ? "دقيقة" : "min"}
          </dd>
        </div>
      </dl>
    </article>
  );
}
