import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptHiringPost,
  adaptHiringPostPreview,
  adaptJobQuestions,
} from "./model";
import type { HiringPostInput } from "./validation";

export class HiringPostClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  create(input: HiringPostInput) {
    const { version: _version, ...createInput } = input;
    return this.write(
      generatedOperationPath("createRecruitmentJob"),
      "POST",
      createInput,
      "recruitment.jobs.create",
    );
  }

  update(jobId: string, input: HiringPostInput) {
    return this.write(
      generatedOperationPath("updateRecruitmentJob", { path: { id: jobId } }),
      "PATCH",
      input,
      "recruitment.jobs.update",
    );
  }

  private write(
    path: `/${string}`,
    method: "POST" | "PATCH",
    input: unknown,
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
      path: generatedOperationPath("getRecruitmentJob", {
        path: { id: jobId },
      }),
      locale,
      parseData: adaptHiringPost,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadHiringQuestions(
  locale: ApiLocale,
  jobId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.jobs.questions",
      path: generatedOperationPath("listJobQuestions", { path: { id: jobId } }),
      locale,
      parseData: adaptJobQuestions,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadHiringPostPreview(
  locale: ApiLocale,
  jobId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.jobs.preview",
      path: generatedOperationPath("previewRecruitmentJob", {
        path: { id: jobId },
      }),
      locale,
      parseData: adaptHiringPostPreview,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function createHiringQuestion(
  locale: ApiLocale,
  jobId: string,
  input: Readonly<{
    promptEn: string;
    promptAr: string;
    responseType: string;
    required: boolean;
    options: readonly string[];
  }>,
  sortOrder: number,
) {
  return apiRequest({
    operationKey: "recruitment.jobs.questions.create",
    path: generatedOperationPath("createJobQuestion", { path: { id: jobId } }),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      ...input,
      sortOrder,
      version: null,
    }),
    parseData: (value) => value,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

export async function updateHiringQuestion(
  locale: ApiLocale,
  question: Readonly<Record<string, unknown>>,
) {
  const id = display(question["id"]);
  return apiRequest({
    operationKey: "recruitment.jobs.questions.update",
    path: generatedOperationPath("updateJobQuestion", { path: { id } }),
    locale,
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      promptEn: question["promptEn"],
      promptAr: question["promptAr"],
      responseType: question["responseType"],
      required: question["required"],
      options: question["options"],
      sortOrder: question["sortOrder"],
      version: question["version"],
    }),
    parseData: (value) => value,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

export async function reorderHiringQuestions(
  locale: ApiLocale,
  jobId: string,
  questionIds: readonly string[],
) {
  return apiRequest({
    operationKey: "recruitment.jobs.questions.reorder",
    path: generatedOperationPath("reorderJobQuestions", {
      path: { id: jobId },
    }),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ questionIds }),
    parseData: (value) => value,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

export async function deleteHiringQuestion(
  locale: ApiLocale,
  questionId: string,
  version: number,
) {
  await apiRequest({
    operationKey: "recruitment.jobs.questions.delete",
    path: generatedOperationPath("deleteJobQuestion", {
      path: { id: questionId },
      query: { version },
    }),
    locale,
    method: "DELETE",
    parseData: () => undefined,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

export async function transitionHiringPost(
  locale: ApiLocale,
  jobId: string,
  action: "publish" | "close" | "archive",
  version: number,
) {
  return apiRequest({
    operationKey: `recruitment.jobs.${action}`,
    path: generatedOperationPath(
      action === "publish"
        ? "publishRecruitmentJob"
        : action === "close"
          ? "closeRecruitmentJob"
          : "archiveRecruitmentJob",
      { path: { id: jobId } },
    ),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ version }),
    parseData: adaptHiringPost,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

export async function loadHiringPosts(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "recruitment.jobs.list",
      path: generatedOperationPath("listRecruitmentJobs"),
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
  const body =
    method === "POST"
      ? (({ version: _version, ...createInput }) => createInput)(input)
      : input;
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
      body: JSON.stringify(body),
      parseData: adaptHiringPost,
      retryMode: "none",
    })
  ).data;
}

export function createHiringPost(locale: ApiLocale, input: HiringPostInput) {
  return writeHiringPost(
    locale,
    generatedOperationPath("createRecruitmentJob"),
    "POST",
    input,
  );
}

export function updateHiringPost(
  locale: ApiLocale,
  jobId: string,
  input: HiringPostInput,
) {
  return writeHiringPost(
    locale,
    generatedOperationPath("updateRecruitmentJob", { path: { id: jobId } }),
    "PATCH",
    input,
  );
}

function display(value: unknown): string {
  return typeof value === "string" || typeof value === "number"
    ? String(value)
    : "";
}
