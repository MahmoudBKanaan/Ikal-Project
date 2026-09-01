import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";
import { requestAndOpenDownloadInNewTab } from "@shared/files/download";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import {
  loadComplaintDetail,
  mutateComplaint,
  requestComplaintAttachmentDownload,
  type ComplaintMutation,
} from "./api";
import { ComplaintsPage } from "./ComplaintsPage";
import type { ComplaintDetail, ComplaintsState } from "./model";

export function ComplaintDetailRuntimePage(props: {
  readonly complaintId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [selected, setSelected] = useState<ComplaintDetail | null>(null);
  const [state, setState] = useState<ComplaintsState>({ kind: "loading" });
  const [attachmentError, setAttachmentError] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const refreshGeneration = useBackendRefresh();

  useEffect(() => {
    const controller = new AbortController();
    void loadComplaintDetail(props.locale, props.complaintId, controller.signal)
      .then((detail) => {
        if (!controller.signal.aborted) {
          setSelected(detail);
          setState({ kind: "success", complaints: [detail] });
        }
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          setState({ kind: runtimeFailureKind(error) });
        }
      });
    return () => {
      controller.abort();
    };
  }, [props.complaintId, props.locale, refreshGeneration]);

  const openAttachment = async (attachmentId: string) => {
    if (selected === null) return;
    const attachment = selected.attachments.find(
      (item) => item.id === attachmentId,
    );
    if (attachment?.downloadable !== true) {
      setAttachmentError(true);
      return;
    }
    setAttachmentError(false);
    try {
      await requestAndOpenDownloadInNewTab(attachmentId, {
        reserveWindow: () => window.open("", "_blank"),
        requestSignedDownload: () =>
          requestComplaintAttachmentDownload(
            props.locale,
            selected.id,
            attachmentId,
          ),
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
      const detail = await loadComplaintDetail(props.locale, selected.id);
      setSelected(detail);
      setState({ kind: "success", complaints: [detail] });
    } catch (error: unknown) {
      setState({ kind: runtimeFailureKind(error) });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <nav
        aria-label={
          props.locale === "ar" ? "التنقل في الشكاوى" : "Complaint navigation"
        }
        className="complaint-detail-back-row"
      >
        <Link className="complaint-detail-back" to="/complaints">
          <span aria-hidden="true">←</span>
          {props.locale === "ar" ? "العودة إلى الشكاوى" : "Back to complaints"}
        </Link>
      </nav>
      <ComplaintsPage
        locale={props.locale}
        scope={props.scope}
        state={state}
        view="detail"
        selected={selected}
        canManage={sessionHasPermission(
          props.session,
          Permission.ComplaintManage,
        )}
        onMutate={runMutation}
        onOpenAttachment={openAttachment}
        attachmentError={attachmentError}
        submitting={submitting}
      />
    </>
  );
}

export default ComplaintDetailRuntimePage;
