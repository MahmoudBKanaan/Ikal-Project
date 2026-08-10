/**
 * Optional local analytics loader (T-010).
 * Never loads before mayLoadOptionalAnalytics(choices) is true.
 * Does not inject production vendors — only a local diagnostic marker.
 */

import { recordApiDiagnostic } from '@shared/api/diagnostics';

import { mayLoadOptionalAnalytics, type ConsentChoices } from './consent-model';

const LOADER_MARKER = 'data-ikal-local-analytics';

let loaded = false;

export function isLocalAnalyticsLoaded(): boolean {
  return loaded;
}

/**
 * Sync optional analytics availability with consent.
 * When analytics is not allowed, any prior local loader is torn down.
 */
export function syncLocalAnalyticsWithConsent(choices: ConsentChoices): void {
  if (!mayLoadOptionalAnalytics(choices)) {
    unloadLocalAnalytics();
    return;
  }
  if (loaded) return;
  if (typeof document === 'undefined') return;

  // Local-only marker element — no third-party scripts until a real provider is approved.
  const marker = document.createElement('meta');
  marker.setAttribute(LOADER_MARKER, 'active');
  marker.setAttribute('name', 'ikal-local-analytics');
  marker.setAttribute('content', 'consented-local-dev');
  document.head.append(marker);
  loaded = true;
  recordApiDiagnostic({
    operationName: 'application.render',
    phase: 'response',
  });
}

export function unloadLocalAnalytics(): void {
  if (typeof document !== 'undefined') {
    document.querySelectorAll(`meta[${LOADER_MARKER}]`).forEach((node) => {
      node.remove();
    });
  }
  loaded = false;
}

export function resetLocalAnalyticsForTests(): void {
  unloadLocalAnalytics();
}
