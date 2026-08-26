import * as Location from 'expo-location';
import { useCartStore } from '@/features/cart/store';
import { loadOutlets, nearestOutlet } from './outlet-api';
import { loadPersistedOutletId, useCatalogContext } from './store';

export type AuthenticatedDestination = '/home' | '/location';

/**
 * Reuses the customer's last branch, or silently derives one when location
 * permission has already been granted. Permission is requested only by the
 * interactive location screen.
 */
export async function resolveAuthenticatedDestination(): Promise<AuthenticatedDestination> {
  const persistedOutletId = await loadPersistedOutletId();
  if (persistedOutletId) return '/home';

  try {
    const permission = await Location.getForegroundPermissionsAsync();
    if (permission.status !== 'granted') return '/location';

    let timer: ReturnType<typeof setTimeout> | undefined;
    try {
      const outletsPromise = loadOutlets();
      const lastKnown = await Location.getLastKnownPositionAsync({
        maxAge: 10 * 60_000,
        requiredAccuracy: 1_000,
      });
      const position = lastKnown
        ? lastKnown
        : await Promise.race([
            Location.getCurrentPositionAsync({
              accuracy: Location.Accuracy.Balanced,
            }),
            new Promise<never>((_, reject) => {
              timer = setTimeout(
                () => reject(new Error('location-timeout')),
                2_000,
              );
            }),
          ]);
      const outlets = await outletsPromise;
      const outlet = nearestOutlet(outlets, position.coords.latitude, position.coords.longitude);
      if (!outlet) return '/location';

      useCatalogContext.getState().selectOutlet(outlet.id);
      useCartStore.getState().setContext(outlet.id, 'MOBILE_DELIVERY');
      return '/home';
    } finally {
      if (timer) clearTimeout(timer);
    }
  } catch {
    return '/location';
  }
}
