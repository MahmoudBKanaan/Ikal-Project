import {
  CAREERS_SCROLL_SESSION_KEY,
  restoreCareersScrollPosition,
  saveCareersScrollPosition,
} from './careers-list-state';

describe('careers list state (Q-008)', () => {
  beforeEach(() => {
    sessionStorage.clear();
  });

  it('saves scroll and clears after restore', () => {
    saveCareersScrollPosition(180);
    expect(sessionStorage.getItem(CAREERS_SCROLL_SESSION_KEY)).toBe('180');
    restoreCareersScrollPosition();
    expect(sessionStorage.getItem(CAREERS_SCROLL_SESSION_KEY)).toBeNull();
  });
});
