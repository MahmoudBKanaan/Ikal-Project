import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import * as Location from 'expo-location';
import { useCartStore } from '@/features/cart/store';
import { loadOutlets, nearestOutlet } from './outlet-api';
import { loadPersistedOutletId, useCatalogContext } from './store';
import { resolveAuthenticatedDestination } from './authenticated-destination';

jest.mock('expo-location', () => ({
  Accuracy: { Balanced: 3 },
  getForegroundPermissionsAsync: jest.fn(),
  getLastKnownPositionAsync: jest.fn(),
  getCurrentPositionAsync: jest.fn(),
}));
jest.mock('./outlet-api', () => ({ loadOutlets: jest.fn(), nearestOutlet: jest.fn() }));
jest.mock('./store', () => ({
  loadPersistedOutletId: jest.fn(),
  useCatalogContext: { getState: jest.fn() },
}));
jest.mock('@/features/cart/store', () => ({
  useCartStore: { getState: jest.fn() },
}));

const selectOutlet = jest.fn();
const setContext = jest.fn();

describe('resolveAuthenticatedDestination', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    jest.mocked(useCatalogContext.getState).mockReturnValue({ selectOutlet } as never);
    jest.mocked(useCartStore.getState).mockReturnValue({ setContext } as never);
    jest.mocked(Location.getLastKnownPositionAsync).mockResolvedValue(null);
  });

  it('uses a recent cached position without starting the slower GPS lookup', async () => {
    jest.mocked(loadPersistedOutletId).mockResolvedValue(undefined);
    jest.mocked(Location.getForegroundPermissionsAsync).mockResolvedValue({ status: 'granted' } as never);
    jest.mocked(Location.getLastKnownPositionAsync).mockResolvedValue({ coords: { latitude: 18.21, longitude: 42.51 } } as never);
    jest.mocked(loadOutlets).mockResolvedValue([]);
    jest.mocked(nearestOutlet).mockReturnValue({ id: 'nearby' } as never);

    await expect(resolveAuthenticatedDestination()).resolves.toBe('/home');
    expect(Location.getCurrentPositionAsync).not.toHaveBeenCalled();
  });

  it('opens home immediately when a branch was previously selected', async () => {
    jest.mocked(loadPersistedOutletId).mockResolvedValue('saved-outlet');
    await expect(resolveAuthenticatedDestination()).resolves.toBe('/home');
    expect(Location.getForegroundPermissionsAsync).not.toHaveBeenCalled();
  });

  it('selects the nearest branch and opens home when permission is already granted', async () => {
    jest.mocked(loadPersistedOutletId).mockResolvedValue(undefined);
    jest.mocked(Location.getForegroundPermissionsAsync).mockResolvedValue({ status: 'granted' } as never);
    jest.mocked(Location.getCurrentPositionAsync).mockResolvedValue({ coords: { latitude: 18.21, longitude: 42.51 } } as never);
    jest.mocked(loadOutlets).mockResolvedValue([]);
    jest.mocked(nearestOutlet).mockReturnValue({ id: 'nearby' } as never);

    await expect(resolveAuthenticatedDestination()).resolves.toBe('/home');
    expect(selectOutlet).toHaveBeenCalledWith('nearby');
    expect(setContext).toHaveBeenCalledWith('nearby', 'MOBILE_DELIVERY');
  });

  it('opens location only when there is no saved branch and permission is not granted', async () => {
    jest.mocked(loadPersistedOutletId).mockResolvedValue(undefined);
    jest.mocked(Location.getForegroundPermissionsAsync).mockResolvedValue({ status: 'undetermined' } as never);
    await expect(resolveAuthenticatedDestination()).resolves.toBe('/location');
    expect(Location.getCurrentPositionAsync).not.toHaveBeenCalled();
  });
});
