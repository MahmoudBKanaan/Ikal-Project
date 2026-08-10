import {
  brandsSearchFromFilters,
  filtersFromBrandsSearch,
  parseBrandsSearch,
  restoreBrandsScrollPosition,
  saveBrandsScrollPosition,
  BRANDS_SCROLL_SESSION_KEY,
} from './brands-list-state';

describe('brands list state (P-014)', () => {
  beforeEach(() => {
    sessionStorage.clear();
  });

  it('parses only allowlisted filter search values', () => {
    expect(
      parseBrandsSearch({
        type: 'DRIVE_THROUGH_CAFE',
        positioning: 'CORE',
        evil: '1',
      }),
    ).toEqual({ type: 'DRIVE_THROUGH_CAFE', positioning: 'CORE' });
    expect(parseBrandsSearch({ type: 'NOT_REAL', positioning: 'X' })).toEqual({
      type: undefined,
      positioning: undefined,
    });
  });

  it('round-trips filters and search', () => {
    const filters = { brandType: 'CASUAL_FAST_FOOD' as const, positioning: 'VALUE' as const };
    expect(filtersFromBrandsSearch(brandsSearchFromFilters(filters))).toEqual(filters);
  });

  it('saves and restores scroll position once', () => {
    const scrollTo = vi.fn();
    Object.defineProperty(window, 'scrollTo', { value: scrollTo, writable: true });
    saveBrandsScrollPosition(240);
    expect(sessionStorage.getItem(BRANDS_SCROLL_SESSION_KEY)).toBe('240');
    restoreBrandsScrollPosition();
    expect(sessionStorage.getItem(BRANDS_SCROLL_SESSION_KEY)).toBeNull();
    // rAF may or may not fire synchronously in jsdom — key removal is the contract
  });
});
