import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { adaptHiringPost } from "./model";
import type { HiringPostInput } from "./validation";

export class HiringPostClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  create(input: HiringPostInput) {
    return this.write(
      "/api/v1/recruitment/jobs",
      "POST",
      input,
      "recruitment.jobs.create",
    );
  }

  update(jobId: string, input: HiringPostInput) {
    return this.write(
      `/api/v1/recruitment/jobs/${encodeURIComponent(jobId)}`,
      "PATCH",
      input,
      "recruitment.jobs.update",
    );
  }

  private write(
    path: `/${string}`,
    method: "POST" | "PATCH",
    input: HiringPostInput,
    operationKey: string,
  ) {
    return this.transport.request({
      operationKey,
      path,
      locale: this.locale(),
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(input),
      parseData: adaptHiringPost,
      retryMode: "none",
    });
  }
}

export async function loadHiringPost(
  locale: ApiLocale,
  jobId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.jobs.detail",
      path: `/api/v1/recruitment/jobs/${encodeURIComponent(jobId)}`,
      locale,
      parseData: adaptHiringPost,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadHiringPosts(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "recruitment.jobs.list",
      path: "/api/v1/recruitment/jobs",
      locale,
      parseData: (value) => {
        if (!Array.isArray(value)) throw new Error("Invalid job list");
        return Object.freeze(value.map(adaptHiringPost));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

async function writeHiringPost(
  locale: ApiLocale,
  path: `/${string}`,
  method: "POST" | "PATCH",
  input: HiringPostInput,
) {
  return (
    await apiRequest({
      operationKey:
        method === "POST"
          ? "recruitment.jobs.create"
          : "recruitment.jobs.update",
      path,
      locale,
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(input),
      parseData: adaptHiringPost,
      retryMode: "none",
    })
  ).data;
}

export function createHiringPost(locale: ApiLocale, input: HiringPostInput) {
  return writeHiringPost(locale, "/api/v1/recruitment/jobs", "POST", input);
}

export function updateHiringPost(
  locale: ApiLocale,
  jobId: string,
  input: HiringPostInput,
) {
  return writeHiringPost(
    locale,
    `/api/v1/recruitment/jobs/${encodeURIComponent(jobId)}`,
    "PATCH",
    input,
  );
}
