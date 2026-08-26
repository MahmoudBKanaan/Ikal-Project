import { describe, expect, it, vi } from 'vitest';
import {
  CATALOG_STALE_TIME_MS,
  catalogQueryOptions,
} from './use-catalog';

vi.mock('@tanstack/react-query', () => ({ useQuery: vi.fn() }));
vi.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
vi.mock('@/shared/config/runtime', () => ({
  runtime: { brandCode: 'LUQMA' },
}));
vi.mock('./catalog-api', () => ({ loadCatalog: vi.fn() }));

describe('catalog query freshness', () => {
  it('refreshes the Luqma public catalog after two minutes', () => {
    expect(CATALOG_STALE_TIME_MS).toBe(120_000);
    expect(catalogQueryOptions('en')).toMatchObject({
      queryKey: ['mobile', 'anonymous', 'LUQMA', 'catalog', 'en'],
      staleTime: 120_000,
      refetchOnMount: 'always',
      refetchInterval: 120_000,
      refetchIntervalInBackground: false,
    });
  });
});
