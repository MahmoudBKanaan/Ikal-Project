import type { ListData } from '@shared/api/generated/types.gen';
import type { PublicJobResponse } from '@shared/api/generated/types.gen';

/**
 * Careers query serialization (Q-002).
 * OpenAPI `ListData` currently defines only optional `query`.
 * filter / sort / page / size are not sent until the contract adds them (CONTRACT-NOTE M-010).
 */

export type CareersListSearch = Readonly<{
  /** Server-supported keyword search (OpenAPI `query`). */
  query?: string;
  /**
   * Client-side jobType refine using values present on the published projection.
   * Not serialized to the jobs API until OpenAPI defines a filter field.
   */
  jobType?: PublicJobResponse['jobType'];
  /**
   * Client-side page index for load-more of the already-fetched list.
   * Not serialized to the jobs API until OpenAPI defines page/size.
   */
  page?: number;
}>;

export type OpenApiJobsListQuery = NonNullable<ListData['query']>;

const JOB_TYPES = new Set<string>([
  'FULL_TIME',
  'PART_TIME',
  'CONTRACT',
  'INTERNSHIP',
  'TEMPORARY',
]);

const MAX_QUERY_LENGTH = 120;

/** Allowlist and bound the public search string — no PII capture. */
export function sanitizeJobsQuery(value: string | undefined): string | undefined {
  if (!value) return undefined;
  const trimmed = value.trim().slice(0, MAX_QUERY_LENGTH);
  if (!trimmed) return undefined;
  // Strip control characters without control-regex eslint pattern
  let cleaned = '';
  for (const char of trimmed) {
    const code = char.codePointAt(0) ?? 0;
    if (code >= 32 && code !== 127) cleaned += char;
  }
  return cleaned.length > 0 ? cleaned : undefined;
}

/**
 * Maps UI search state to the exact OpenAPI list query object.
 * Only includes fields that exist on `ListData.query`.
 */
export function serializeJobsListQuery(search: CareersListSearch): OpenApiJobsListQuery {
  const query = sanitizeJobsQuery(search.query);
  // Explicitly do not attach filter/sort/page/size — not in OpenAPI snapshot.
  return query ? { query } : {};
}

export function parseCareersSearch(search: Record<string, unknown>): CareersListSearch {
  const queryRaw = typeof search.query === 'string' ? search.query : undefined;
  const typeRaw = typeof search.jobType === 'string' ? search.jobType.trim() : '';
  const pageRaw = search.page;
  const page =
    typeof pageRaw === 'number' && Number.isFinite(pageRaw) && pageRaw >= 1
      ? Math.floor(pageRaw)
      : typeof pageRaw === 'string' && /^\d+$/u.test(pageRaw)
        ? Math.max(1, Number(pageRaw))
        : undefined;

  return {
    query: sanitizeJobsQuery(queryRaw),
    jobType:
      typeRaw && JOB_TYPES.has(typeRaw)
        ? (typeRaw as PublicJobResponse['jobType'])
        : undefined,
    page,
  };
}

export function careersSearchToRouter(search: CareersListSearch): Record<string, string | undefined> {
  return {
    ...(search.query ? { query: search.query } : {}),
    ...(search.jobType ? { jobType: search.jobType } : {}),
    ...(search.page && search.page > 1 ? { page: String(search.page) } : {}),
  };
}
