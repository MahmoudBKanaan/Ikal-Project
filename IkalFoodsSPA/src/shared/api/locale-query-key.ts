/**
 * Back-compat re-exports. Prefer `query-keys.ts` / `@shared/api` for new code (L-015).
 */
export {
  isQueryForLocale,
  isQueryForDomain,
  isQueryForRoute,
  isPublicQueryKey,
  localizedQueryKey,
  publicKeys,
  publicQueryKey,
} from './query-keys';

export type {
  PublicQueryKey,
  PublicQueryParams,
  PublicQueryRoute,
} from './query-keys';
