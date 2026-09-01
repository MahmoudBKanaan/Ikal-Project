import { requestTextInput } from "@shared/ui/confirmation-flow";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  ManagementFormDialog,
  ManagementStateBanner,
} from "@shared/ui/management-workspace";
import { textValue } from "@shared/ui/management-workspace-utils";
import { useState } from "react";
import type { OpsModuleDefinition } from "./catalog";
import type { OpsModuleState } from "./model";

export function OpsModulePage({
  locale,
  module,
  state,
  canManage = false,
  canApprove = false,
  onCreate,
  onAction,
}: {
  readonly locale: "ar" | "en";
  readonly module: OpsModuleDefinition;
  readonly state: OpsModuleState;
  readonly canManage?: boolean;
  readonly canApprove?: boolean;
  readonly onCreate?: (
    request: Record<string, unknown>,
    path?: `/${string}`,
  ) => Promise<void>;
  readonly onAction?: (
    id: string,
    action: string,
    reason?: string,
  ) => Promise<void>;
}) {
  const ar = locale === "ar";
  const [editor, setEditor] = useState(false);
  const [createPath, setCreatePath] = useState<`/${string}` | undefined>();
  const [statusFilter, setStatusFilter] = useState("");
  const records = (state.kind === "success" ? state.records : []).filter(
    (record) => statusFilter === "" || record.status === statusFilter,
  );
  return (
    <section aria-labelledby={`${module.id}-title`}>
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", module.titleAr] : ["Home", module.titleEn]
        }
        title={ar ? module.titleAr : module.titleEn}
      />
      <h1 id={`${module.id}-title`}>{ar ? module.titleAr : module.titleEn}</h1>
      <ManagementStateBanner
        kind={
          state.kind === "success"
            ? "success"
            : state.kind === "empty"
              ? "empty"
              : state.kind === "submitting"
                ? "submitting"
                : state.kind === "loading"
                  ? "loading"
                  : "integration-error"
        }
        labels={{
          empty: ar ? "لا توجد سجلات" : "No records",
          success: ar ? module.titleAr : module.titleEn,
        }}
        locale={locale}
      />
      {canManage && onCreate !== undefined ? (
        <button
          onClick={() => {
            setCreatePath(undefined);
            setEditor(true);
          }}
          type="button"
        >
          {ar ? module.createAr : module.createEn}
        </button>
      ) : null}
      <label className="md-select-control">
        <span className="visually-hidden">{ar ? "الحالة" : "Status"}</span>
        <select
          aria-label={ar ? "الحالة" : "Status"}
          onChange={(event) => {
            setStatusFilter(event.currentTarget.value);
          }}
          value={statusFilter}
        >
          <option value="">{ar ? "الحالة: الكل" : "Status: All"}</option>
          {Array.from(
            new Set(
              (state.kind === "success" ? state.records : []).map(
                (record) => record.status,
              ),
            ),
          ).map((status) => (
            <option key={status} value={status}>
              {status}
            </option>
          ))}
        </select>
      </label>
      {state.kind === "success" && state.extras
        ? state.extras.map((extra, index) => (
            <section key={extra.titleEn}>
              <h2>{ar ? extra.titleAr : extra.titleEn}</h2>
              {canManage &&
              onCreate !== undefined &&
              module.extraLists?.[index] ? (
                <button
                  onClick={() => {
                    setCreatePath(module.extraLists?.[index]?.path);
                    setEditor(true);
                  }}
                  type="button"
                >
                  {ar ? `إنشاء ${extra.titleAr}` : `Create ${extra.titleEn}`}
                </button>
              ) : null}
              <ul>
                {extra.records.map((record) => (
                  <li key={record.id}>
                    {ar ? record.nameAr : record.nameEn} — {record.status}
                  </li>
                ))}
              </ul>
            </section>
          ))
        : null}
      {records.length > 0 ? (
        <ul>
          {records.map((record) => (
            <li key={record.id}>
              <article>
                <h2>{ar ? record.nameAr : record.nameEn}</h2>
                <dl>
                  <div>
                    <dt>{ar ? "الرمز" : "Code"}</dt>
                    <dd>
                      <bdi>{record.code ?? record.id}</bdi>
                    </dd>
                  </div>
                  <div>
                    <dt>{ar ? "الحالة" : "Status"}</dt>
                    <dd>{record.status}</dd>
                  </div>
                  {record.amount ? (
                    <div>
                      <dt>{ar ? "المبلغ" : "Amount"}</dt>
                      <dd>
                        <bdi>
                          {record.currency === null
                            ? record.amount
                            : formatCurrencyAmount(
                                record.amount,
                                record.currency,
                                locale,
                              )}
                        </bdi>
                      </dd>
                    </div>
                  ) : null}
                </dl>
                {module.actions
                  .filter((action) =>
                    module.id === "payroll" &&
                    ["approve", "post"].includes(action)
                      ? canApprove
                      : canManage,
                  )
                  .map((action) => (
                    <button
                      key={action}
                      onClick={() => {
                        void (async () => {
                          const needsReason = [
                            "reject",
                            "cancel",
                            "failed",
                            "restore",
                          ].includes(action);
                          const reason = needsReason
                            ? await requestTextInput(
                                ar ? "السبب" : "Reason",
                                "IFM action",
                              )
                            : undefined;
                          if (
                            needsReason &&
                            (reason == null || reason.trim() === "")
                          )
                            return;
                          await onAction?.(
                            record.id,
                            action,
                            reason ?? undefined,
                          );
                        })();
                      }}
                      type="button"
                    >
                      {action}
                    </button>
                  ))}
              </article>
            </li>
          ))}
        </ul>
      ) : null}
      {editor ? (
        <ManagementFormDialog
          locale={locale}
          onCancel={() => {
            setEditor(false);
          }}
          onSubmit={(data) => {
            void onCreate?.(
              module.id === "payroll"
                ? {
                    legalEntityId: textValue(data, "legalEntityId"),
                    periodStart: textValue(data, "periodStart"),
                    periodEnd: textValue(data, "periodEnd"),
                    currency: textValue(data, "currency") || "SAR",
                  }
                : {
                    nameEn: textValue(data, "nameEn"),
                    nameAr: textValue(data, "nameAr"),
                    code: textValue(data, "code") || undefined,
                    notes: textValue(data, "notes") || undefined,
                    amount: textValue(data, "amount") || undefined,
                    currency: "SAR",
                    customerId: textValue(data, "customerId") || undefined,
                    employeeId: textValue(data, "employeeId") || undefined,
                    reason: textValue(data, "notes") || undefined,
                  },
              createPath,
            );
            setEditor(false);
          }}
          submitting={state.kind === "submitting"}
          title={ar ? module.createAr : module.createEn}
        >
          {module.id === "payroll" ? (
            <>
              <label>
                {ar ? "الكيان القانوني" : "Legal entity ID"}
                <input name="legalEntityId" required />
              </label>
              <label>
                {ar ? "بداية الفترة" : "Period start"}
                <input name="periodStart" required type="date" />
              </label>
              <label>
                {ar ? "نهاية الفترة" : "Period end"}
                <input name="periodEnd" required type="date" />
              </label>
              <label>
                {ar ? "العملة" : "Currency"}
                <input
                  defaultValue="SAR"
                  maxLength={3}
                  name="currency"
                  required
                />
              </label>
            </>
          ) : (
            <>
              <label>
                {ar ? "الاسم الإنجليزي" : "English name"}
                <input name="nameEn" required />
              </label>
              <label>
                {ar ? "الاسم العربي" : "Arabic name"}
                <input name="nameAr" required />
              </label>
              <label>
                {ar ? "الرمز" : "Code"}
                <input name="code" />
              </label>
              <label>
                {ar ? "المبلغ" : "Amount"}
                <input name="amount" inputMode="decimal" />
              </label>
              <label>
                {ar ? "معرّف العميل" : "Customer ID"}
                <input name="customerId" />
              </label>
              <label>
                {ar ? "معرّف الموظف" : "Employee ID"}
                <input name="employeeId" />
              </label>
              <label>
                {ar ? "ملاحظات / السبب" : "Notes / reason"}
                <textarea name="notes" />
              </label>
            </>
          )}
        </ManagementFormDialog>
      ) : null}
    </section>
  );
}
