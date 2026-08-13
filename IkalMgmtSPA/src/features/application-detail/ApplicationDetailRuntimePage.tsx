import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useState } from "react";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { changeApplicationStatusRequest, loadApplicationDetail } from "./api";
import { ApplicationDetailPage } from "./ApplicationDetailPage";
import type { ApplicationDetailState } from "./model";

export function ApplicationDetailRuntimePage(props: {
  readonly applicationId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.applicationId,
      generation,
    ]),
    (signal) =>
      loadApplicationDetail(props.locale, props.applicationId, signal),
  );
  const state: ApplicationDetailState =
    result.kind === "success"
      ? {
          kind: "success",
          application: result.value,
          canChangeStatus:
            props.session?.effectivePermissions.includes(
              "recruitment.manage",
            ) ?? false,
          canDownloadCv: false,
        }
      : result;
  return (
    <ApplicationDetailPage
      {...props}
      fileAdapterAvailable={false}
      onChangeStatus={async (status) => {
        if (submitting) return;
        setSubmitting(true);
        try {
          await changeApplicationStatusRequest(
            props.locale,
            props.applicationId,
            status,
          );
          setGeneration((value) => value + 1);
        } finally {
          setSubmitting(false);
        }
      }}
      state={submitting ? { kind: "submitting" } : state}
    />
  );
}

export default ApplicationDetailRuntimePage;
