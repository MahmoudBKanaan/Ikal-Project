import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptApplicantCommunication,
  adaptApplicationCvScan,
  adaptApplicationDetail,
  adaptApplicationInterviews,
  adaptApplicationNotes,
  adaptApplicationStatusChangeResult,
  adaptSignedCvDownloadGrant,
  type ApplicationInterview,
  type ApplicationStatus,
  type CommunicationChannel,
  type InterviewStatus,
} from "./model";

export async function loadApplicationDetail(
  locale: ApiLocale,
  applicationId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.applications.detail",
      path: generatedOperationPath("getRecruitmentApplication", {
        path: { id: applicationId },
      }),
      locale,
      parseData: adaptApplicationDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadApplicationNotes(
  locale: ApiLocale,
  applicationId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.applications.notes",
      path: generatedOperationPath("applicationNotes", {
        path: { id: applicationId },
      }),
      locale,
      parseData: adaptApplicationNotes,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function createApplicationNote(
  locale: ApiLocale,
  applicationId: string,
  nameEn: string,
  nameAr: string,
) {
  return apiRequest({
    operationKey: "recruitment.applications.notes.create",
    path: generatedOperationPath("createApplicationNote", {
      path: { id: applicationId },
    }),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      nameEn,
      nameAr,
      notes: nameEn,
      parentId: applicationId,
    }),
    parseData: (value) => value,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

export async function loadApplicationInterviews(
  locale: ApiLocale,
  applicationId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.applications.interviews",
      path: generatedOperationPath("listApplicationInterviews", {
        path: { id: applicationId },
      }),
      locale,
      parseData: adaptApplicationInterviews,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function createApplicationInterview(
  locale: ApiLocale,
  applicationId: string,
  scheduledAt: string,
  location: string,
) {
  return apiRequest({
    operationKey: "recruitment.applications.interviews.create",
    path: generatedOperationPath("createApplicationInterview", {
      path: { id: applicationId },
    }),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      scheduledAt,
      location,
      meetingUrl: null,
      notes: null,
      status: "SCHEDULED",
    }),
    parseData: (value) => value,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

export async function updateApplicationInterview(
  locale: ApiLocale,
  interviewId: string,
  body: {
    readonly scheduledAt: string;
    readonly location: string | null;
    readonly meetingUrl: string | null;
    readonly notes: string | null;
    readonly status: InterviewStatus;
  },
) {
  return apiRequest({
    operationKey: "recruitment.applications.interviews.update",
    path: generatedOperationPath("updateApplicationInterview", {
      path: { id: interviewId },
    }),
    locale,
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
    parseData: (value) => value,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

export async function sendApplicantCommunication(
  locale: ApiLocale,
  applicationId: string,
  body: {
    readonly channel: CommunicationChannel;
    readonly subjectEn: string;
    readonly subjectAr: string;
    readonly bodyEn: string;
    readonly bodyAr: string;
  },
) {
  return (
    await apiRequest({
      operationKey: "recruitment.applications.messages.send",
      path: generatedOperationPath("sendApplicantCommunication", {
        path: { id: applicationId },
      }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
      parseData: adaptApplicantCommunication,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}

export async function changeApplicationStatusRequest(
  locale: ApiLocale,
  applicationId: string,
  status: ApplicationStatus,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.applications.change-status",
      path: generatedOperationPath("changeRecruitmentApplicationStatus", {
        path: { id: applicationId },
      }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ status }),
      parseData: adaptApplicationStatusChangeResult,
      retryMode: "none",
    })
  ).data;
}

export async function loadApplicationCvScan(
  locale: ApiLocale,
  cvFileId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.applications.cv.scan",
      path: generatedOperationPath("getFileScanStatus", {
        path: { id: cvFileId },
      }),
      locale,
      parseData: (value) => adaptApplicationCvScan(value, cvFileId),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function requestApplicationCvDownload(
  locale: ApiLocale,
  cvFileId: string,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.applications.cv.download",
      path: generatedOperationPath("createFileDownloadUrl", {
        path: { id: cvFileId },
      }),
      locale,
      method: "POST",
      parseData: adaptSignedCvDownloadGrant,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}

export function interviewUpdateBody(
  interview: ApplicationInterview,
  patch: {
    readonly location?: string;
    readonly status?: InterviewStatus;
    readonly scheduledAt?: string;
  },
) {
  return {
    scheduledAt: patch.scheduledAt ?? interview.scheduledAt,
    location: patch.location ?? interview.location,
    meetingUrl: interview.meetingUrl,
    notes: interview.notes,
    status: patch.status ?? interview.status,
  };
}
