import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptHiringPost,
  adaptHiringPostList,
  adaptHiringPostPreview,
  adaptJobQuestions,
} from "./model";
import type { JobQuestionInput, JobQuestionViewModel } from "./model";
import type { HiringPostInput } from "./validation";

export class HiringPostClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  create(input: HiringPostInput, questions: readonly JobQuestionInput[] = []) {
    const { version: _version, ...createInput } = input;
    void _version;
    return this.write(
      generatedOperationPath("createRecruitmentJob"),
      "POST",
      createJobPostBody(createInput, questions),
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
    responseType: JobQuestionInput["responseType"];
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
  question: JobQuestionViewModel,
) {
  const id = question.id;
  return apiRequest({
    operationKey: "recruitment.jobs.questions.update",
    path: generatedOperationPath("updateJobQuestion", { path: { id } }),
    locale,
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      promptEn: question.promptEn,
      promptAr: question.promptAr,
      responseType: question.responseType,
      required: question.required,
      options: question.options,
      sortOrder: question.sortOrder,
      version: question.version,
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
      parseData: adaptHiringPostList,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

async function writeHiringPost(
  locale: ApiLocale,
  path: `/${string}`,
  method: "POST" | "PATCH",
  body: unknown,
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
      body: JSON.stringify(body),
      parseData: adaptHiringPost,
      retryMode: "none",
    })
  ).data;
}

export function createHiringPost(
  locale: ApiLocale,
  input: HiringPostInput,
  questions: readonly JobQuestionInput[] = [],
) {
  const { version: _version, ...createInput } = input;
  void _version;
  return writeHiringPost(
    locale,
    generatedOperationPath("createRecruitmentJob"),
    "POST",
    createJobPostBody(createInput, questions),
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

function createJobPostBody(
  input: Omit<HiringPostInput, "version">,
  questions: readonly JobQuestionInput[],
) {
  return {
    ...input,
    ...(questions.length === 0
      ? {}
      : {
          questions: questions.map((question, sortOrder) => ({
            promptEn: question.promptEn,
            promptAr: question.promptAr,
            responseType: question.responseType,
            required: question.required,
            options: [...question.options],
            sortOrder,
          })),
        }),
  };
}
