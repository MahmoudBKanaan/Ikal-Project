import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import * as Location from 'expo-location';
import { router } from 'expo-router';
import { useCartStore } from '@/features/cart/store';
import { LocationScreen } from './LocationScreen';
import { useCatalogContext } from './store';

jest.mock('expo-router', () => ({ router: { replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'ar' }));
jest.mock('expo-location', () => ({ Accuracy: { Balanced: 3 }, requestForegroundPermissionsAsync: jest.fn(), getCurrentPositionAsync: jest.fn() }));
jest.mock('./use-catalog', () => ({ useCatalog: () => ({ data: { categories: [], items: [], outletIds: ['outlet-one'] }, isLoading: false, isError: false, refetch: jest.fn() }) }));

describe('LocationScreen', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    useCatalogContext.setState({ outletId: undefined, favorites: [] });
    useCartStore.setState({ outletId: undefined, channel: 'MOBILE_PICKUP', lines: [] });
  });

  it('uses device permission and continues with a server-derived outlet', async () => {
    jest.mocked(Location.requestForegroundPermissionsAsync).mockResolvedValue({ status: 'granted' } as unknown as Awaited<ReturnType<typeof Location.requestForegroundPermissionsAsync>>);
    jest.mocked(Location.getCurrentPositionAsync).mockResolvedValue({ coords: { latitude: 18.2, longitude: 42.5 } } as unknown as Awaited<ReturnType<typeof Location.getCurrentPositionAsync>>);
    const screen = render(<LocationScreen />);
    fireEvent.press(screen.getByTestId('location-automatic'));
    await waitFor(() => expect(Location.getCurrentPositionAsync).toHaveBeenCalled());
    expect(useCatalogContext.getState().outletId).toBe('outlet-one');
    expect(router.replace).toHaveBeenCalledWith('/home');
  });

  it('opens manual outlet selection when permission is denied', async () => {
    jest.mocked(Location.requestForegroundPermissionsAsync).mockResolvedValue({ status: 'denied' } as unknown as Awaited<ReturnType<typeof Location.requestForegroundPermissionsAsync>>);
    const screen = render(<LocationScreen />);
    fireEvent.press(screen.getByTestId('location-automatic'));
    await waitFor(() => expect(screen.getByTestId('manual-outlets')).toBeTruthy());
    expect(router.replace).not.toHaveBeenCalled();
  });
});
