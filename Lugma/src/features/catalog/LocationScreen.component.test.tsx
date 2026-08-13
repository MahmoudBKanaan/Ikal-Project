import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import * as Location from 'expo-location';
import { router } from 'expo-router';
import { StyleSheet } from 'react-native';
import { useCartStore } from '@/features/cart/store';
import { LocationScreen } from './LocationScreen';
import { useCatalogContext } from './store';

jest.mock('expo-router', () => ({ router: { replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'ar' }));
jest.mock('expo-location', () => ({ Accuracy: { Balanced: 3 }, requestForegroundPermissionsAsync: jest.fn(), getCurrentPositionAsync: jest.fn() }));
jest.mock('./use-outlets', () => ({ useOutlets: () => ({ data: [
  { id: 'outlet-one', nameEn: 'Abha Branch', nameAr: 'فرع أبها', displayName: 'فرع أبها', outletType: 'PHYSICAL_BRANCH', city: 'Abha', latitude: 18.2164, longitude: 42.5053, isDefault: false },
  { id: 'outlet-default', nameEn: 'Riyadh Flagship', nameAr: 'فرع الرياض', displayName: 'فرع الرياض', outletType: 'PHYSICAL_BRANCH', city: 'Riyadh', latitude: 24.7136, longitude: 46.6753, isDefault: true },
], isLoading: false, isError: false, refetch: jest.fn() }) }));

describe('LocationScreen', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    useCatalogContext.setState({ outletId: undefined, favorites: [] });
    useCartStore.setState({ outletId: undefined, channel: 'MOBILE_PICKUP', lines: [] });
  });

  it('anchors percentage-based Arabic hero and subtitle layout to the viewport', () => {
    const screen = render(<LocationScreen />);
    const scrollView = screen.UNSAFE_getByType(require('react-native').ScrollView);
    expect(scrollView.props.contentContainerStyle).toEqual(expect.objectContaining({ width: '100%' }));
    expect(screen.getByTestId('location-hero').props.style).toEqual(expect.objectContaining({ width: '94%' }));
    expect(StyleSheet.flatten(screen.getByTestId('location-subtitle').props.style)).toEqual(expect.objectContaining({ width: '80%', textAlign: 'right', alignSelf: 'center' }));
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

  it('uses the backend default outlet when location selection is skipped', () => {
    const screen = render(<LocationScreen />);
    expect(screen.getByText('تصفح كضيف')).toBeTruthy();
    fireEvent.press(screen.getByTestId('location-later'));
    expect(useCatalogContext.getState().outletId).toBe('outlet-default');
    expect(useCartStore.getState()).toMatchObject({ outletId: 'outlet-default', channel: 'MOBILE_PICKUP' });
    expect(router.replace).toHaveBeenCalledWith('/home');
  });
});
