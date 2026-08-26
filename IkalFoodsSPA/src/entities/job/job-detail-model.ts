import { jobTypeLabel } from './job-type-label';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';

/**
 * Job Detail view model (Q-009–Q-012).
 * Never invents salary, benefits, sponsorship, dates, or response promises.
 */

export type JobDetailSection = Readonly<{
  id: string;
  /** Semantic section key for a11y / tests. */
  kind: 'overview' | 'requirements' | 'notes';
  titleKey: 'overview' | 'requirements' | 'notes';
  paragraphs: readonly string[];
}>;

export type JobDetailProjection = Readonly<{
  id: string;
  title: string;
  jobType?: PublicJobResponse['jobType'];
  jobTypeLabel?: string;
  publishedAt?: string;
  locationLabel?: string;
  contextLabel?: string;
  sections: readonly JobDetailSection[];
  /**
   * Q-012: Apply is allowed only when the server returned this job successfully.
   * OpenAPI has no separate status field — a successful get is the applicability signal.
   * Closed/missing/unpublished are generic not-found, not a readable closed page.
   */
  isApplicable: true;
  /** Explicit non-invention markers for tests / acceptance. */
  inventsSalary: false;
  inventsBenefits: false;
  inventsSponsorship: false;
  inventsClosingDate: false;
  inventsResponsePromise: false;
}>;

const FORBIDDEN_INVENTION_KEYS =
  /salary|benefit|visa|sponsor|nationality|guarantee|response time|we will reply|closing date|deadline/iu;

function paragraphsFromText(text: string | undefined): string[] {
  if (!text?.trim()) return [];
  return text
    .split(/\n{2,}|\r\n{2,}/u)
    .map((block) => block.trim())
    .filter(Boolean)
    .flatMap((block) => {
      // Also split single newlines that look like list-ish lines when short
      const lines = block
        .split(/\r?\n/u)
        .map((line) => line.trim())
        .filter(Boolean);
      return lines.length > 1 && lines.every((line) => line.length < 160) ? lines : [block];
    });
}

function readOptionalLabel(job: PublicJobResponse, keys: readonly string[]): string | undefined {
  const record = job as PublicJobResponse & Record<string, unknown>;
  for (const key of keys) {
    if (FORBIDDEN_INVENTION_KEYS.test(key)) continue;
    const value = record[key];
    if (typeof value === 'string' && value.trim()) return value.trim();
  }
  return undefined;
}

/**
 * Q-012: a successful public job projection is currently applicable.
 * The SPA does not invent open/closed from dates alone.
 */
export function isJobCurrentlyApplicable(job: PublicJobResponse): boolean {
  return Boolean(job.id?.trim() && job.title?.trim());
}

export function buildJobDetailProjection(
  job: PublicJobResponse,
  locale = 'en',
): JobDetailProjection | null {
  const id = job.id?.trim();
  const title = job.title?.trim();
  if (!id || !title) return null;

  const sections: JobDetailSection[] = [];

  const overview = paragraphsFromText(job.description);
  if (overview.length > 0) {
    sections.push({
      id: 'overview',
      kind: 'overview',
      titleKey: 'overview',
      paragraphs: overview,
    });
  }

  const requirements = paragraphsFromText(job.requirements);
  if (requirements.length > 0) {
    sections.push({
      id: 'requirements',
      kind: 'requirements',
      titleKey: 'requirements',
      paragraphs: requirements,
    });
  }

  return {
    id,
    title,
    jobType: job.jobType,
    jobTypeLabel: jobTypeLabel(job.jobType, locale),
    publishedAt: job.publishedAt,
    locationLabel: readOptionalLabel(job, ['locationLabel', 'location', 'city']),
    contextLabel: readOptionalLabel(job, ['brandName', 'context', 'department']),
    sections,
    isApplicable: true,
    inventsSalary: false,
    inventsBenefits: false,
    inventsSponsorship: false,
    inventsClosingDate: false,
    inventsResponsePromise: false,
  };
}

export const JOB_DETAIL_FORBIDDEN_COPY_PATTERN =
  /\bsalary\b|\bbenefits?\b|\bvisa\b|\bsponsor(ship)?\b|\bnationality\b|\bwe will (reply|respond)\b|\bguaranteed?\b/iu;
