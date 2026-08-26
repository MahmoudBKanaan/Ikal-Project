import { jobTypeLabel } from './job-type-label';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';

/** Client page size for load-more of an already-fetched list (no API page/size). */
export const CAREERS_CLIENT_PAGE_SIZE = 10;

export type CareersJobListItem = Readonly<{
  job: PublicJobResponse;
  id: string;
  title: string;
  summary?: string;
  jobType?: PublicJobResponse['jobType'];
  jobTypeLabel?: string;
  /** Optional location only when a future contract field is present — never invented. */
  locationLabel?: string;
  /** Optional brand/context only when present on projection — never invented. */
  contextLabel?: string;
  publishedAt?: string;
  /** Listed jobs are active published — open for apply. */
  showApply: true;
}>;

function firstNonEmpty(...values: (string | undefined)[]): string | undefined {
  for (const value of values) {
    const trimmed = value?.trim();
    if (trimmed) return trimmed;
  }
  return undefined;
}

/**
 * Optional fields may appear if the backend expands the projection without regen.
 * Never invent location/brand; only read known optional keys if strings.
 */
function readOptionalLabel(job: PublicJobResponse, keys: readonly string[]): string | undefined {
  const record = job as PublicJobResponse & Record<string, unknown>;
  for (const key of keys) {
    const value = record[key];
    if (typeof value === 'string' && value.trim()) return value.trim();
  }
  return undefined;
}

export function toCareersJobListItem(
  job: PublicJobResponse,
  locale = 'en',
): CareersJobListItem | null {
  const id = job.id?.trim();
  const title = firstNonEmpty(job.title);
  if (!id || !title) return null;

  return {
    job,
    id,
    title,
    summary: firstNonEmpty(job.description),
    jobType: job.jobType,
    jobTypeLabel: jobTypeLabel(job.jobType, locale),
    locationLabel: readOptionalLabel(job, ['locationLabel', 'location', 'city']),
    contextLabel: readOptionalLabel(job, ['brandName', 'context', 'department']),
    publishedAt: job.publishedAt,
    showApply: true,
  };
}

/** Q-003: map server list as active published jobs (backend owns publication). */
export function buildCareersJobList(
  jobs: readonly PublicJobResponse[],
  locale = 'en',
): readonly CareersJobListItem[] {
  const items: CareersJobListItem[] = [];
  for (const job of jobs) {
    const item = toCareersJobListItem(job, locale);
    if (item) items.push(item);
  }
  return items;
}

export function jobTypeOptionsFromList(
  items: readonly CareersJobListItem[],
): readonly NonNullable<PublicJobResponse['jobType']>[] {
  return [
    ...new Set(
      items
        .map((item) => item.jobType)
        .filter((value): value is NonNullable<PublicJobResponse['jobType']> => Boolean(value)),
    ),
  ].sort();
}

/** Newest first when publishedAt is present (client-side; no OpenAPI sort field). */
export function sortJobsByNewest(items: readonly CareersJobListItem[]): CareersJobListItem[] {
  return [...items].sort((left, right) => {
    const leftTime = left.publishedAt ? Date.parse(left.publishedAt) : 0;
    const rightTime = right.publishedAt ? Date.parse(right.publishedAt) : 0;
    return rightTime - leftTime;
  });
}

export function filterJobsByType(
  items: readonly CareersJobListItem[],
  jobType: PublicJobResponse['jobType'] | undefined,
): CareersJobListItem[] {
  if (!jobType) return [...items];
  return items.filter((item) => item.jobType === jobType);
}

/**
 * Locale-tolerant search normalization for partial job matching.
 * Arabic marks/tatweel and common alef/ya variants must not prevent a match.
 */
export function normalizeCareersSearchText(value: string): string {
  return value
    .normalize('NFKD')
    .replaceAll(/\p{M}/gu, '')
    .replaceAll('\u0640', '')
    .replaceAll(/[إأآٱ]/gu, 'ا')
    .replaceAll('ى', 'ي')
    .replaceAll('ؤ', 'و')
    .replaceAll('ئ', 'ي')
    .replaceAll('ة', 'ه')
    .toLocaleLowerCase()
    .replaceAll(/\s+/gu, ' ')
    .trim();
}

/** Partial, case-insensitive keyword matching across published job copy. */
export function filterJobsByQuery(
  items: readonly CareersJobListItem[],
  query: string | undefined,
): CareersJobListItem[] {
  const normalizedQuery = normalizeCareersSearchText(query ?? '');
  if (!normalizedQuery) return [...items];
  const terms = normalizedQuery.split(' ');

  return items.filter((item) => {
    const searchableText = normalizeCareersSearchText(
      [
        item.title,
        item.summary,
        item.job.requirements,
        item.jobTypeLabel,
        item.locationLabel,
        item.contextLabel,
      ]
        .filter(Boolean)
        .join(' '),
    );
    return terms.every((term) => searchableText.includes(term));
  });
}

export function paginateJobs(
  items: readonly CareersJobListItem[],
  page: number,
  pageSize: number = CAREERS_CLIENT_PAGE_SIZE,
): Readonly<{
  visible: CareersJobListItem[];
  hasMore: boolean;
  total: number;
}> {
  const safePage = Math.max(1, page);
  const end = safePage * pageSize;
  return {
    visible: items.slice(0, end),
    hasMore: end < items.length,
    total: items.length,
  };
}
