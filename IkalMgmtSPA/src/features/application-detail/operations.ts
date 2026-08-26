import {
  requestAndOpenDownload,
  type DownloadDependencies,
} from "@shared/files/download";

import {
  adaptApplicationStatusChangeResult,
  createApplicationStatusChangeRequest,
  statusChangeNotifiesApplicant,
  type ApplicationStatus,
  type ApplicationStatusChangeResult,
} from "./model";

export interface ApplicationStatusChangeDependencies {
  readonly confirm: (status: ApplicationStatus) => boolean | Promise<boolean>;
  readonly changeStatus: (
    applicationId: string,
    request: { readonly status: ApplicationStatus },
  ) => Promise<unknown>;
}

export async function downloadApplicationCv(
  cvFileId: string,
  dependencies: DownloadDependencies,
): Promise<void> {
  await requestAndOpenDownload(cvFileId, dependencies);
}

export async function changeApplicationStatus(
  applicationId: string,
  status: ApplicationStatus,
  dependencies: ApplicationStatusChangeDependencies,
): Promise<ApplicationStatusChangeResult | null> {
  const request = createApplicationStatusChangeRequest(status);
  if (!(await dependencies.confirm(request.status))) return null;
  return adaptApplicationStatusChangeResult(
    await dependencies.changeStatus(applicationId, request),
  );
}

export function statusChangeConsequence(
  status: ApplicationStatus,
  ar: boolean,
): string {
  if (statusChangeNotifiesApplicant(status)) {
    return ar
      ? "سيحاول الخادم إشعار المتقدم. التسليم ملك للخادم ولا يُؤكد من هذه الشاشة."
      : "The backend will attempt to notify the applicant. Delivery is server-owned and is not confirmed here.";
  }
  return ar
    ? "سيتم تغيير الحالة على الخادم دون إشعار ظاهر للمتقدم لهذه الحالة."
    : "The backend will change status without an applicant-visible notification for this status.";
}
