import type { PublicJobResponse } from '@shared/api/generated/types.gen';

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

  return {
    id: asString(data.id),
    title: asString(data.title),
    description: asString(data.description),
    requirements: asString(data.requirements),
    jobType,
    publishedAt: asString(data.publishedAt),
  };
}

export function parsePublicJobList(data: unknown): PublicJobResponse[] {
  if (!Array.isArray(data)) {
    throw new Error('Public job list must be an array.');
  }
  return data.map(parsePublicJob);
}
