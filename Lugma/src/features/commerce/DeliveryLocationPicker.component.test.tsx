import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import * as Location from 'expo-location';
import { DeliveryLocationPicker } from './DeliveryLocationPicker';
import { resolveCanonicalLocation } from './canonical-location-resolution';

const mockCreateAddress = jest.fn();
const mockUpdateAddress = jest.fn();
let mockLocale: 'ar' | 'en' = 'en';

jest.mock('expo-location', () => ({
  Accuracy: { High: 5 },
  requestForegroundPermissionsAsync: jest.fn(),
  hasServicesEnabledAsync: jest.fn(),
  getCurrentPositionAsync: jest.fn(),
  reverseGeocodeAsync: jest.fn(),
}));
jest.mock('expo-constants', () => ({
  default: { expoConfig: { extra: { googleMapsEnabled: false } } },
}));
jest.mock('react-native-maps', () => ({
  __esModule: true,
  default: () => null,
  Marker: () => null,
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('./commerce-api', () => ({
  createAddress: (...args: unknown[]) => mockCreateAddress(...args),
  updateAddress: (...args: unknown[]) => mockUpdateAddress(...args),
}));
jest.mock('./canonical-location-resolution', () => ({
  resolveCanonicalLocation: jest.fn(),
}));
jest.mock('./use-location-search', () => ({
  useLocationSearch: () => ({
    cityQuery: '',
    setCityQuery: jest.fn(),
    neighborhoodQuery: '',
    setNeighborhoodQuery: jest.fn(),
    cities: [
      { id: 'abha-city', name: 'Abha', nameAr: 'ابها', nameEn: 'Abha' },
      { id: 'riyadh-city', name: 'Riyadh', nameAr: 'الرياض', nameEn: 'Riyadh' },
    ],
    neighborhoods: [
      {
        id: 'abha-manhal',
        cityId: 'abha-city',
        name: 'Al Manhal Dist.',
        nameAr: 'حي المنهل',
        nameEn: 'Al Manhal Dist.',
      },
    ],
    cityLoading: false,
    neighborhoodLoading: false,
    cityError: undefined,
    neighborhoodError: undefined,
    retryCities: jest.fn(),
    retryNeighborhoods: jest.fn(),
  }),
}));

describe('DeliveryLocationPicker', () => {
  beforeEach(() => {
    mockLocale = 'en';
    mockCreateAddress.mockReset().mockResolvedValue({ id: 'created' } as never);
    mockUpdateAddress.mockReset().mockResolvedValue({ id: 'home' } as never);
    jest.mocked(Location.requestForegroundPermissionsAsync).mockReset();
    jest
      .mocked(Location.hasServicesEnabledAsync)
      .mockReset()
      .mockResolvedValue(true);
    jest.mocked(Location.getCurrentPositionAsync).mockReset();
    jest.mocked(Location.reverseGeocodeAsync).mockReset();
    jest.mocked(resolveCanonicalLocation).mockReset();
  });

  it('restores saved ids and localized names when editing', () => {
    mockLocale = 'ar';
    const screen = render(
      <DeliveryLocationPicker
        initialAddress={{
          id: 'home',
          label: 'Home',
          city: 'Abha',
          district: 'Al Manhal Dist.',
          cityId: 'abha-city',
          neighborhoodId: 'abha-manhal',
          cityAr: 'ابها',
          cityEn: 'Abha',
          districtAr: 'حي المنهل',
          districtEn: 'Al Manhal Dist.',
          addressLine: 'Street 1',
          latitude: 18.2164,
          longitude: 42.5053,
        }}
        rtl
        onCancel={jest.fn()}
        onSaved={jest.fn(async () => undefined)}
      />,
    );

    expect(
      screen.getByTestId('delivery-location-city-selected').props.children,
    ).toBe('ابها');
    expect(
      screen.getByTestId('delivery-location-district-selected').props.children,
    ).toBe('حي المنهل');
    expect(
      screen.getByTestId('save-delivery-location').props.accessibilityState,
    ).toMatchObject({ disabled: true });
  });

  it('clears the neighborhood when the city changes', () => {
    const screen = render(
      <DeliveryLocationPicker
        rtl={false}
        onCancel={jest.fn()}
        onSaved={jest.fn(async () => undefined)}
      />,
    );

    fireEvent.press(
      screen.getByTestId('delivery-location-city-option-abha-city'),
    );
    fireEvent.press(
      screen.getByTestId('delivery-location-district-option-abha-manhal'),
    );
    expect(
      screen.getByTestId('delivery-location-district-selected').props.children,
    ).toBe('Al Manhal Dist.');

    fireEvent.changeText(
      screen.getByTestId('delivery-location-city-input'),
      'Riyadh',
    );
    expect(
      screen.queryByTestId('delivery-location-district-selected'),
    ).toBeNull();
    fireEvent.press(
      screen.getByTestId('delivery-location-city-option-riyadh-city'),
    );
    expect(
      screen.queryByTestId('delivery-location-district-selected'),
    ).toBeNull();
  });

  it('maps automatic location results onto canonical catalogue selections', async () => {
    const city = { id: 'abha-city', name: 'Abha', nameEn: 'Abha' };
    const neighborhood = {
      id: 'abha-manhal',
      cityId: 'abha-city',
      name: 'Al Manhal Dist.',
      nameEn: 'Al Manhal Dist.',
    };
    jest.mocked(Location.requestForegroundPermissionsAsync).mockResolvedValue({
      granted: true,
    } as never);
    jest.mocked(Location.getCurrentPositionAsync).mockResolvedValue({
      coords: { latitude: 18.2164, longitude: 42.5053 },
    } as never);
    jest
      .mocked(Location.reverseGeocodeAsync)
      .mockResolvedValue([
        { city: 'Abha', district: 'Al Manhal', street: 'King Fahd Road' },
      ] as never);
    jest.mocked(resolveCanonicalLocation).mockResolvedValue({
      city,
      neighborhood,
    });

    const screen = render(
      <DeliveryLocationPicker
        rtl={false}
        onCancel={jest.fn()}
        onSaved={jest.fn(async () => undefined)}
      />,
    );
    fireEvent.changeText(screen.getByTestId('delivery-location-label'), 'Home');
    fireEvent.press(screen.getByTestId('use-current-delivery-location'));

    await waitFor(() =>
      expect(
        screen.getByTestId('delivery-location-city-selected').props.children,
      ).toBe('Abha'),
    );
    expect(
      screen.getByTestId('delivery-location-district-selected').props.children,
    ).toBe('Al Manhal Dist.');
    expect(resolveCanonicalLocation).toHaveBeenCalledWith(
      expect.objectContaining({ city: 'Abha', district: 'Al Manhal' }),
    );
    expect(
      screen.getByTestId('save-delivery-location').props.accessibilityState,
    ).toMatchObject({ disabled: false });
    expect(screen.getByText('Automatic location captured')).toBeTruthy();
  });

  it('requires enabled device location services for automatic GPS', async () => {
    jest.mocked(Location.requestForegroundPermissionsAsync).mockResolvedValue({
      granted: true,
    } as never);
    jest.mocked(Location.hasServicesEnabledAsync).mockResolvedValue(false);
    const screen = render(
      <DeliveryLocationPicker
        rtl={false}
        onCancel={jest.fn()}
        onSaved={jest.fn(async () => undefined)}
      />,
    );

    fireEvent.press(screen.getByTestId('use-current-delivery-location'));

    expect(
      await screen.findByText('Enable device location services and try again.'),
    ).toBeTruthy();
    expect(Location.getCurrentPositionAsync).not.toHaveBeenCalled();
    expect(
      screen.getByTestId('save-delivery-location').props.accessibilityState,
    ).toMatchObject({ disabled: true });
  });
});
