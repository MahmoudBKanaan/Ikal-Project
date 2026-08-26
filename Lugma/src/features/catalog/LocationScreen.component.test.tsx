import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import * as Location from 'expo-location';
import { router } from 'expo-router';
import { ScrollView, StyleSheet } from 'react-native';
import { useCartStore } from '@/features/cart/store';
import { getLocationHeroTopMargin, LocationScreen } from './LocationScreen';
import { useCatalogContext } from './store';

let mockLocale: 'ar' | 'en' = 'ar';

jest.mock('expo-router', () => ({ router: { replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('expo-location', () => ({
  Accuracy: { Balanced: 3 },
  requestForegroundPermissionsAsync: jest.fn(),
  getCurrentPositionAsync: jest.fn(),
}));
jest.mock('./use-outlets', () => ({
  useOutlets: () => ({
    data: [
      {
        id: 'outlet-one',
        nameEn: 'Abha Branch',
        nameAr: 'فرع أبها',
        displayName: 'فرع أبها',
        outletType: 'PHYSICAL_BRANCH',
        city: 'Abha',
        latitude: 18.2164,
        longitude: 42.5053,
        isDefault: false,
      },
      {
        id: 'outlet-default',
        nameEn: 'Riyadh Flagship',
        nameAr: 'فرع الرياض',
        displayName: 'فرع الرياض',
        outletType: 'PHYSICAL_BRANCH',
        city: 'Riyadh',
        latitude: 24.7136,
        longitude: 46.6753,
        isDefault: true,
      },
    ],
    isLoading: false,
    isError: false,
    refetch: jest.fn(),
  }),
}));

describe('LocationScreen', () => {
  beforeEach(() => {
    mockLocale = 'ar';
    jest.clearAllMocks();
    useCatalogContext.setState({ outletId: undefined, favorites: [] });
    useCartStore.setState({
      outletId: undefined,
      channel: 'MOBILE_PICKUP',
      lines: [],
    });
  });

  it('renders the enlarged Arabic hero lower while anchoring the subtitle to the card edge', () => {
    const screen = render(<LocationScreen />);
    const scrollView = screen.UNSAFE_getByType(ScrollView);
    expect(scrollView.props.contentContainerStyle).toEqual(
      expect.objectContaining({ width: '100%' }),
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('location-hero').props.style),
    ).toEqual(
      expect.objectContaining({
        width: 342,
        height: 207,
        marginTop: expect.any(Number),
      }),
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('location-subtitle').props.style),
    ).toEqual(
      expect.objectContaining({
        width: 'auto',
        textAlign: 'right',
        writingDirection: 'rtl',
      }),
    );
    expect(
      StyleSheet.flatten(
        screen.getByTestId('location-subtitle-row').props.style,
      ),
    ).toEqual(
      expect.objectContaining({
        width: '78%',
        direction: 'ltr',
        alignItems: 'flex-end',
      }),
    );
  });

  it('moves the Arabic hero down by five percent of viewport height', () => {
    expect(getLocationHeroTopMargin(844)).toBeCloseTo(32.2);
  });

  it('uses the same hero draw size and offset in English as in Arabic', () => {
    mockLocale = 'en';
    const screen = render(<LocationScreen />);
    expect(
      StyleSheet.flatten(screen.getByTestId('location-hero').props.style),
    ).toEqual(
      expect.objectContaining({
        width: 342,
        height: 207,
        marginTop: expect.any(Number),
      }),
    );
  });

  it('uses English label-left icon-right actions and a left-to-right info card', () => {
    mockLocale = 'en';
    const screen = render(<LocationScreen />);

    for (const testID of [
      'location-automatic',
      'location-manual',
      'location-later',
    ]) {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toEqual(expect.objectContaining({ flexDirection: 'row-reverse' }));
    }
    for (const testID of ['location-automatic', 'location-manual']) {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toEqual(
        expect.objectContaining({ paddingLeft: 36, paddingRight: 32 }),
      );
    }
    expect(
      StyleSheet.flatten(screen.getByTestId('location-later').props.style)
        .paddingLeft,
    ).not.toBe(18);
    expect(screen.getByText('Guest Login')).toBeTruthy();
    expect(screen.queryByText('Explore as guest')).toBeNull();
    expect(
      StyleSheet.flatten(
        screen.getByText('Use my current location').props.style,
      ),
    ).toEqual(expect.objectContaining({ fontSize: 18 }));
    expect(
      StyleSheet.flatten(
        screen.getByText('Choose the nearest branch.').props.style,
      ),
    ).toEqual(expect.objectContaining({ fontSize: 15.84 }));
    expect(
      StyleSheet.flatten(screen.getByText('Guest Login').props.style),
    ).toEqual(expect.objectContaining({ fontSize: 21.6 }));

    expect(
      StyleSheet.flatten(screen.getByTestId('location-info-card').props.style),
    ).toEqual(expect.objectContaining({ flexDirection: 'row' }));
    expect(
      StyleSheet.flatten(
        screen.getByTestId('location-info-line-outlet').props.style,
      ),
    ).toEqual(expect.objectContaining({ flexDirection: 'row' }));
    expect(
      StyleSheet.flatten(
        screen.getByText('Find an available outlet.').props.style,
      ),
    ).toEqual(expect.objectContaining({ fontSize: 14.4, lineHeight: 19.2 }));
  });

  it('uses device permission and continues with a server-derived outlet', async () => {
    jest
      .mocked(Location.requestForegroundPermissionsAsync)
      .mockResolvedValue({ status: 'granted' } as unknown as Awaited<
        ReturnType<typeof Location.requestForegroundPermissionsAsync>
      >);
    jest.mocked(Location.getCurrentPositionAsync).mockResolvedValue({
      coords: { latitude: 18.2, longitude: 42.5 },
    } as unknown as Awaited<
      ReturnType<typeof Location.getCurrentPositionAsync>
    >);
    const screen = render(<LocationScreen />);
    fireEvent.press(screen.getByTestId('location-automatic'));
    await waitFor(() =>
      expect(Location.getCurrentPositionAsync).toHaveBeenCalled(),
    );
    expect(useCatalogContext.getState().outletId).toBe('outlet-one');
    expect(router.replace).toHaveBeenCalledWith('/home');
  });

  it('opens manual outlet selection when permission is denied', async () => {
    jest
      .mocked(Location.requestForegroundPermissionsAsync)
      .mockResolvedValue({ status: 'denied' } as unknown as Awaited<
        ReturnType<typeof Location.requestForegroundPermissionsAsync>
      >);
    const screen = render(<LocationScreen />);
    fireEvent.press(screen.getByTestId('location-automatic'));
    await waitFor(() =>
      expect(screen.getByTestId('manual-outlets')).toBeTruthy(),
    );
    expect(router.replace).not.toHaveBeenCalled();
  });

  it('uses the backend default outlet when location selection is skipped', () => {
    const screen = render(<LocationScreen />);
    expect(screen.getByText('تصفح كضيف')).toBeTruthy();
    fireEvent.press(screen.getByTestId('location-later'));
    expect(useCatalogContext.getState().outletId).toBe('outlet-default');
    expect(useCartStore.getState()).toMatchObject({
      outletId: 'outlet-default',
      channel: 'MOBILE_PICKUP',
    });
    expect(router.replace).toHaveBeenCalledWith('/home');
  });
});
