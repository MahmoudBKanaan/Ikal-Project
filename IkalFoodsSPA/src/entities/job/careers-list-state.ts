/**
 * Careers list scroll restore when returning from Job Detail (Q-008).
 * Query / filter / page live in URL search (already preserved by history).
 */

export const CAREERS_SCROLL_SESSION_KEY = 'ikal.public.careers.scrollY';

export function saveCareersScrollPosition(scrollY: number = window.scrollY): void {
  try {
    sessionStorage.setItem(CAREERS_SCROLL_SESSION_KEY, String(Math.max(0, Math.round(scrollY))));
  } catch {
    // private mode — skip
  }
}

export function restoreCareersScrollPosition(): void {
  try {
    const raw = sessionStorage.getItem(CAREERS_SCROLL_SESSION_KEY);
    if (raw === null) return;
    sessionStorage.removeItem(CAREERS_SCROLL_SESSION_KEY);
    const scrollY = Number(raw);
    if (!Number.isFinite(scrollY) || scrollY < 0) return;
    requestAnimationFrame(() => {
      window.scrollTo({ top: scrollY, left: 0, behavior: 'auto' });
    });
  } catch {
    // ignore
  }
}
