import { useEffect, useState } from "react";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import {
  loadComplaintDetail,
  loadComplaints,
  mutateComplaint,
  requestComplaintAttachmentDownload,
  type ComplaintMutation,
} from "./api";
import { ComplaintsPage } from "./ComplaintsPage";
import {
  defaultComplaintQueueFilters,
  type ComplaintDetail,
  type ComplaintsState,
} from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";
import { requestAndOpenDownload } from "@shared/files/download";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

export function ComplaintsRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [state, setState] = useState<ComplaintsState>({ kind: "loading" });
  const [selected, setSelected] = useState<ComplaintDetail | null>(null);
  const [attachmentError, setAttachmentError] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [mutationGeneration, setMutationGeneration] = useState(0);
  const refreshGeneration = useBackendRefresh();

  useEffect(() => {
    const controller = new AbortController();
    void loadComplaints(
      props.locale,
      {
        ...defaultComplaintQueueFilters,
        brandId: props.scope.brand?.id ?? null,
      },
      controller.signal,
    )
      .then((page) => {
        if (!controller.signal.aborted) {
          setState(
            page.complaints.length === 0
              ? { kind: "empty" }
              : { kind: "success", complaints: page.complaints },
          );
        }
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setState({ kind: failureKind(error) });
      });
    return () => {
      controller.abort();
    };
  }, [props.locale, props.scope, refreshGeneration, mutationGeneration]);

  const selectComplaint = async (complaintId: string) => {
    setAttachmentError(false);
    setSelected(await loadComplaintDetail(props.locale, complaintId));
  };
  const openAttachment = async (attachmentId: string) => {
    if (selected === null) return;
    const attachment = selected.attachments.find(
      (item) => item.id === attachmentId,
    );
    if (attachment === undefined || !attachment.downloadable) {
      setAttachmentError(true);
      return;
    }
    setAttachmentError(false);
    try {
      await requestAndOpenDownload(attachmentId, {
        requestSignedDownload: () =>
          requestComplaintAttachmentDownload(
            props.locale,
            selected.id,
            attachmentId,
          ),
        openDownload: (url) => {
          window.open(url, "_blank", "noopener,noreferrer");
        },
      });
    } catch {
      setAttachmentError(true);
    }
  };
  const runMutation = async (mutation: ComplaintMutation) => {
    if (selected === null || submitting) return;
    setSubmitting(true);
    try {
      await mutateComplaint(props.locale, selected.id, mutation);
      setSelected(await loadComplaintDetail(props.locale, selected.id));
      setMutationGeneration((generation) => generation + 1);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <ComplaintsPage
      {...props}
      canManage={sessionHasPermission(
        props.session,
        Permission.ComplaintManage,
      )}
      onMutate={runMutation}
      onOpenAttachment={openAttachment}
      onSelect={selectComplaint}
      selected={selected}
      attachmentError={attachmentError}
      submitting={submitting}
      state={state}
    />
  );
}

function failureKind(
  error: unknown,
): Exclude<ComplaintsState["kind"], "success"> {
  return runtimeFailureKind(error);
}

export default ComplaintsRuntimePage;
