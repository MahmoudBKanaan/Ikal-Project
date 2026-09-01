import type { PublicJobQuestionResponse, PublicJobResponse } from '@shared/api/generated/types.gen';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function asString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value.trim() : undefined;
}

const JOB_TYPES = new Set<string>([
  'FULL_TIME',
  'PART_TIME',
  'CONTRACT',
  'INTERNSHIP',
  'TEMPORARY',
]);

const QUESTION_RESPONSE_TYPES = new Set<NonNullable<PublicJobQuestionResponse['responseType']>>([
  'SHORT_TEXT',
  'LONG_TEXT',
  'SINGLE_CHOICE',
  'MULTIPLE_CHOICE',
  'BOOLEAN',
]);

function parseQuestion(data: unknown): PublicJobQuestionResponse | null {
  if (!isRecord(data)) return null;
  const id = asString(data.id);
  const prompt = asString(data.prompt);
  const responseType = asString(data.responseType) as
    NonNullable<PublicJobQuestionResponse['responseType']> | undefined;
  if (!id || !prompt || !responseType || !QUESTION_RESPONSE_TYPES.has(responseType)) return null;

  const options = Array.isArray(data.options)
    ? data.options.flatMap((option) => {
        const normalized = asString(option);
        return normalized ? [normalized] : [];
      })
    : [];
  const sortOrder =
    typeof data.sortOrder === 'number' &&
    Number.isSafeInteger(data.sortOrder) &&
    data.sortOrder >= 0
      ? data.sortOrder
      : 0;

  return {
    id,
    prompt,
    responseType,
    required: data.required === true,
    options,
    sortOrder,
  };
}

/**
 * Parses a public job projection (active published jobs from the list/detail contracts).
 */
export function parsePublicJob(data: unknown): PublicJobResponse {
  if (!isRecord(data)) {
    throw new Error('Public job projection must be an object.');
  }

  const jobTypeRaw = asString(data.jobType);
  const jobType =
    jobTypeRaw && JOB_TYPES.has(jobTypeRaw)
      ? (jobTypeRaw as PublicJobResponse['jobType'])
      : undefined;
  const questions = Array.isArray(data.questions)
    ? data.questions
        .flatMap((question) => {
          const parsed = parseQuestion(question);
          return parsed ? [parsed] : [];
        })
        .sort((left, right) => (left.sortOrder ?? 0) - (right.sortOrder ?? 0))
    : [];

  return {
    id: asString(data.id),
    title: asString(data.title),
    description: asString(data.description),
    requirements: asString(data.requirements),
    jobType,
    publishedAt: asString(data.publishedAt),
    applicationsOpenAt: asString(data.applicationsOpenAt),
    applicationsCloseAt: asString(data.applicationsCloseAt),
    questions,
  };
}

export function parsePublicJobList(data: unknown): PublicJobResponse[] {
  if (!Array.isArray(data)) {
    throw new Error('Public job list must be an array.');
  }
  return data.map(parsePublicJob);
}
