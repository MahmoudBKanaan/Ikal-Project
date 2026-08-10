import {
  requestAndOpenDownload,
  type DownloadDependencies,
} from "@shared/files/download";

import {
  adaptApplicationStatusChangeResult,
  createApplicationStatusChangeRequest,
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
