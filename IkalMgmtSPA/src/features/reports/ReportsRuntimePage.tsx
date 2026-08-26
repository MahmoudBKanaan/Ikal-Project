import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { downloadCompletedReportExport } from "@shared/reports/report-export";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { ReportsPage } from "./ReportsPage";
import { createReportExport, loadReportDefinitions, runReport } from "./api";
import type { ReportParameters, ReportResultViewModel } from "./model";

export function ReportsRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const scopeKey = JSON.stringify([
    props.scope.company?.id,
    props.scope.legalEntity?.id,
    props.scope.brand?.id,
    props.scope.outlet?.id,
    props.scope.kitchen?.id,
  ]);
  const [reportResult, setReportResult] = useState<{
    readonly scopeKey: string;
    readonly value: ReportResultViewModel;
  } | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    (signal) => loadReportDefinitions(props.locale, props.scope, signal),
  );
  const run = async (
    code: string,
    parameters: ReportParameters,
    exportFile: boolean,
  ) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      if (exportFile) {
        const created = await createReportExport(
          props.locale,
          props.scope,
          code,
          parameters,
        );
        if (typeof created.id !== "string")
          throw new Error("Invalid report export");
        await downloadCompletedReportExport(
          props.locale,
          created.id,
          `reports.export-status.${code}`,
        );
      } else {
        setReportResult({
          scopeKey,
          value: await runReport(props.locale, props.scope, code, parameters),
        });
      }
      setGeneration((value) => value + 1);
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <ReportsPage
      locale={props.locale}
      scope={props.scope}
      {...(sessionHasPermission(props.session, Permission.AnalyticsExport)
        ? {
            onExport: (code: string, parameters: ReportParameters) => {
              void run(code, parameters, true);
            },
          }
        : {})}
      onRun={(code, parameters) => {
        void run(code, parameters, false);
      }}
      state={
        submitting
          ? { kind: "submitting" }
          : result.kind === "success"
            ? {
                kind: "success",
                definitions: result.value,
                result:
                  reportResult?.scopeKey === scopeKey
                    ? reportResult.value
                    : null,
              }
            : result.kind === "loading"
              ? { kind: "loading" }
              : { kind: result.kind }
      }
    />
  );
}

export default ReportsRuntimePage;
