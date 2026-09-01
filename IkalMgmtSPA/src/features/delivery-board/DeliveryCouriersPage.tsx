import type { SyntheticEvent } from "react";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type { CourierViewModel, DeliveryBoardState } from "./model";

export function DeliveryCouriersPage({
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
  const couriers = state.kind === "success" ? state.board.couriers : [];
  return (
    <section aria-labelledby="delivery-couriers-title">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التوصيل", "المندوبون"]
            : ["Home", "Delivery", "Couriers"]
        }
        title={ar ? "مندوبو التوصيل" : "Delivery couriers"}
      />
      <h1 id="delivery-couriers-title">
        {ar ? "مندوبو التوصيل" : "Delivery couriers"}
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
            {courierStateMessage(state.kind, ar)}
          </p>
          {retryable(state.kind) && onRetry !== undefined ? (
            <button onClick={onRetry} type="button">
              {ar ? "إعادة المحاولة" : "Try again"}
            </button>
          ) : null}
        </div>
      ) : (
        <ul>
          {couriers.map((courier) => (
            <li key={courier.id}>
              <CourierCard ar={ar} courier={courier} />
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
              displayName: field(data, "displayName"),
              employeeId: empty(data.get("employeeId")),
              userId: empty(data.get("userId")),
            });
          }}
        >
          <fieldset>
            <legend>{ar ? "مندوب جديد" : "New courier"}</legend>
            <label>
              Outlet ID
              <input defaultValue={outletId ?? ""} name="outletId" required />
            </label>
            <label>
              {ar ? "الرمز" : "Code"}
              <input name="code" required />
            </label>
            <label>
              {ar ? "الاسم" : "Display name"}
              <input name="displayName" required />
            </label>
            <label>
              {ar ? "معرّف الموظف" : "Employee ID"}
              <input name="employeeId" />
            </label>
            <label>
              {ar ? "معرّف المستخدم" : "User ID"}
              <input name="userId" />
            </label>
            <button type="submit">{ar ? "حفظ المندوب" : "Save courier"}</button>
          </fieldset>
        </form>
      ) : null}
    </section>
  );
}

function courierStateMessage(
  kind: Exclude<DeliveryBoardState["kind"], "success">,
  ar: boolean,
): string {
  if (kind === "loading" || kind === "submitting")
    return ar ? "جارٍ تحميل المندوبين" : "Loading couriers";
  if (kind === "empty") return ar ? "لا يوجد مندوبون" : "No delivery couriers";
  if (kind === "permission-limited")
    return ar
      ? "لا تملك صلاحية عرض المندوبين"
      : "Delivery permission is required";
  return ar
    ? "تعذر تحميل مندوبي التوصيل"
    : "Delivery couriers could not be loaded";
}

function retryable(kind: DeliveryBoardState["kind"]): boolean {
  return ["integration-error", "offline", "rate-limited", "conflict"].includes(
    kind,
  );
}

function CourierCard({
  ar,
  courier,
}: {
  readonly ar: boolean;
  readonly courier: CourierViewModel;
}) {
  return (
    <article>
      <h2>{courier.displayName}</h2>
      <p>
        {courier.code} — {operationalValueLabel(courier.status, ar)} —{" "}
        {operationalValueLabel(courier.availability, ar)}
      </p>
    </article>
  );
}

function field(data: FormData, name: string): string {
  const value = data.get(name);
  return typeof value === "string" ? value.trim() : "";
}

function empty(value: FormDataEntryValue | null): string | null {
  const text = typeof value === "string" ? value.trim() : "";
  return text === "" ? null : text;
}
