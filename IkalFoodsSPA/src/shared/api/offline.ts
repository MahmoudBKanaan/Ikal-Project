/**
 * Offline detection and route-specific read/write behavior (L-012).
 *
 * - Public reads may use previously approved cached content when React Query still holds it.
 * - Contact, job application, CV upload, and other mutations are blocked while offline.
 */

export type PublicOperationClass = 'read' | 'write' | 'upload';

export type OfflineOperationDecision = Readonly<{
  online: boolean;
  operationClass: PublicOperationClass;
  /** Whether a new network request may be started. */
  allowNetwork: boolean;
  /** Whether a route may render previously fetched public data. */
  allowCachedRead: boolean;
  /** Whether a public mutation/upload may proceed. */
  allowWrite: boolean;
  reason: 'online' | 'offline-read-cache-only' | 'offline-write-blocked';
}>;

export function isPublicClientOffline(
  onlineProbe: () => boolean = () =>
    typeof navigator === 'undefined' ? true : navigator.onLine,
): boolean {
  return !onlineProbe();
}

export function resolveOfflineOperation(
  operationClass: PublicOperationClass,
  onlineProbe?: () => boolean,
): OfflineOperationDecision {
  const online = !isPublicClientOffline(onlineProbe);

  if (online) {
    return Object.freeze({
      online: true,
      operationClass,
      allowNetwork: true,
      allowCachedRead: true,
      allowWrite: true,
      reason: 'online',
    });
  }

  if (operationClass === 'read') {
    return Object.freeze({
      online: false,
      operationClass,
      allowNetwork: false,
      allowCachedRead: true,
      allowWrite: false,
      reason: 'offline-read-cache-only',
    });
  }

  return Object.freeze({
    online: false,
    operationClass,
    allowNetwork: false,
    allowCachedRead: false,
    allowWrite: false,
    reason: 'offline-write-blocked',
  });
}

export function subscribeToOnlineStatus(listener: () => void): () => void {
  if (typeof window === 'undefined') return () => undefined;
  window.addEventListener('online', listener);
  window.addEventListener('offline', listener);
  return () => {
    window.removeEventListener('online', listener);
    window.removeEventListener('offline', listener);
  };
}
