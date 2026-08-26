import { useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import {
  useBackendResource,
  type BackendResourceState,
} from "@shared/api/use-backend-resource";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import {
  normalizePermissionSet,
  sessionHasPermission,
} from "@shared/permissions/permission-set";
import {
  changeApplicationStatusRequest,
  createApplicationInterview,
  createApplicationNote,
  loadApplicationCvScan,
  loadApplicationDetail,
  loadApplicationInterviews,
  loadApplicationNotes,
  requestApplicationCvDownload,
  sendApplicantCommunication,
  updateApplicationInterview,
} from "./api";
import { ApplicationDetailPage } from "./ApplicationDetailPage";
import { downloadApplicationCv } from "./operations";
import {
  applicationDetailAccess,
  applicationDetailPermissions,
  type ApplicantCommunication,
  type ApplicationCvScan,
  type ApplicationDetailAccess,
  type ApplicationDetailState,
  type ApplicationDetailViewModel,
  type ApplicationInterview,
  type ApplicationNote,
  type ApplicationSectionLoad,
  type ApplicationStatusChangeResult,
} from "./model";

interface ApplicationDetailLoad {
  readonly application: ApplicationDetailViewModel;
  readonly notes: ApplicationSectionLoad<readonly ApplicationNote[]>;
  readonly interviews: ApplicationSectionLoad<readonly ApplicationInterview[]>;
  readonly cvScan: ApplicationSectionLoad<ApplicationCvScan | null>;
}

export function ApplicationDetailRuntimePage(props: {
  readonly applicationId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [lastCommunication, setLastCommunication] =
    useState<ApplicantCommunication | null>(null);
  const [lastStatusChange, setLastStatusChange] =
    useState<ApplicationStatusChangeResult | null>(null);
  const [cvDownloadError, setCvDownloadError] = useState(false);
  const access = applicationDetailAccess(
    normalizePermissionSet(props.session?.effectivePermissions ?? []),
  );
  const result = useBackendResource<ApplicationDetailLoad | null>(
    JSON.stringify([
      props.locale,
      props.scope,
      props.applicationId,
      generation,
      access.mayRead,
      access.mayReadNotes,
      access.mayReadInterviews,
      access.mayRequestCvDownload,
      access.mayReadCv,
    ]),
    async (signal) => {
      if (!access.mayRead) return null;
      const application = await loadApplicationDetail(
        props.locale,
        props.applicationId,
        signal,
      );
      const [notes, interviews, cvScan] = await Promise.all([
        loadSection(access.mayReadNotes, () =>
          loadApplicationNotes(props.locale, props.applicationId, signal),
        ),
        loadSection(access.mayReadInterviews, () =>
          loadApplicationInterviews(props.locale, props.applicationId, signal),
        ),
        loadSection(
          Boolean(
            access.mayReadCv &&
            access.mayRequestCvDownload &&
            application.cvFileId,
          ),
          () =>
            loadApplicationCvScan(
              props.locale,
              application.cvFileId ?? "",
              signal,
            ),
        ),
      ]);
      return { application, notes, interviews, cvScan };
    },
  );
  const canManage = sessionHasPermission(
    props.session,
    applicationDetailPermissions.manage,
  );
  const state = toState(
    result,
    access,
    lastCommunication,
    lastStatusChange,
    cvDownloadError,
  );
  const refresh = () => {
    setGeneration((value) => value + 1);
  };
  return (
    <ApplicationDetailPage
      {...props}
      fileAdapterAvailable={access.mayReadCv}
      onChangeStatus={
        canManage
          ? async (status) => {
              if (submitting) return;
              setSubmitting(true);
              try {
                const changed = await changeApplicationStatusRequest(
                  props.locale,
                  props.applicationId,
                  status,
                );
                setLastStatusChange(changed);
                refresh();
              } finally {
                setSubmitting(false);
              }
            }
          : undefined
      }
      onCreateNote={
        access.mayWriteNotes
          ? async (nameEn, nameAr) => {
              await createApplicationNote(
                props.locale,
                props.applicationId,
                nameEn,
                nameAr,
              );
              refresh();
            }
          : undefined
      }
      onCreateInterview={
        access.mayScheduleInterview
          ? async (scheduledAt, location) => {
              await createApplicationInterview(
                props.locale,
                props.applicationId,
                scheduledAt,
                location,
              );
              refresh();
            }
          : undefined
      }
      onUpdateInterview={
        access.mayUpdateInterview
          ? async (interviewId, body) => {
              await updateApplicationInterview(props.locale, interviewId, body);
              refresh();
            }
          : undefined
      }
      onSendCommunication={
        access.mayCommunicate
          ? async (body) => {
              const receipt = await sendApplicantCommunication(
                props.locale,
                props.applicationId,
                body,
              );
              setLastCommunication(receipt);
            }
          : undefined
      }
      onDownloadCv={
        access.mayRequestCvDownload
          ? async () => {
              const cvFileId =
                result.kind === "success" && result.value !== null
                  ? result.value.application.cvFileId
                  : null;
              if (cvFileId === null) return;
              setCvDownloadError(false);
              try {
                await downloadApplicationCv(cvFileId, {
                  requestSignedDownload: async () =>
                    requestApplicationCvDownload(props.locale, cvFileId),
                  openDownload: (url) => {
                    window.open(url, "_blank", "noopener,noreferrer");
                  },
                });
              } catch {
                setCvDownloadError(true);
              }
            }
          : undefined
      }
      state={submitting ? { kind: "submitting" } : state}
    />
  );
}

export default ApplicationDetailRuntimePage;

async function loadSection<T>(
  allowed: boolean,
  load: () => Promise<T>,
): Promise<ApplicationSectionLoad<T>> {
  if (!allowed) return { kind: "hidden" };
  try {
    return { kind: "success", value: await load() };
  } catch (error: unknown) {
    const kind = runtimeFailureKind(error);
    if (kind === "permission-limited" || kind === "not-found") {
      return { kind: "permission-limited" };
    }
    return { kind };
  }
}

function toState(
  result: BackendResourceState<ApplicationDetailLoad | null>,
  access: ApplicationDetailAccess,
  lastCommunication: ApplicantCommunication | null,
  lastStatusChange: ApplicationStatusChangeResult | null,
  cvDownloadError: boolean,
): ApplicationDetailState {
  if (result.kind !== "success") {
    if (!access.mayRead) return { kind: "permission-limited" };
    return result;
  }
  if (result.value === null) return { kind: "permission-limited" };
  const loaded = result.value;
  const notes = unwrapNotes(loaded.notes);
  const interviews = unwrapInterviews(loaded.interviews);
  const cvScan = loaded.cvScan.kind === "success" ? loaded.cvScan.value : null;
  const canDownloadCv =
    access.mayRequestCvDownload &&
    access.mayReadCv &&
    loaded.application.cvFileId !== null &&
    (cvScan === null || cvScan.availability === "available") &&
    !cvDownloadError;
  return {
    kind: "success",
    application: loaded.application,
    canChangeStatus: access.mayChangeStatus,
    canDownloadCv,
    access,
    notes,
    interviews,
    cvScan,
    lastCommunication,
    lastStatusChange,
    notesState: loaded.notes,
    interviewsState: loaded.interviews,
    cvState: loaded.cvScan,
  };
}

function unwrapNotes(
  section: ApplicationSectionLoad<readonly ApplicationNote[]>,
): readonly ApplicationNote[] {
  return section.kind === "success" ? section.value : [];
}

function unwrapInterviews(
  section: ApplicationSectionLoad<readonly ApplicationInterview[]>,
): readonly ApplicationInterview[] {
  return section.kind === "success" ? section.value : [];
}
