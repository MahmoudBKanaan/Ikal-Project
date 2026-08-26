import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import {
  fireEvent,
  render,
  waitFor,
  within,
} from '@testing-library/react-native';
import * as Location from 'expo-location';
import { router } from 'expo-router';
import { StyleSheet } from 'react-native';
import { ApiError } from '@/shared/api/errors';
import { useCartStore } from '@/features/cart/store';
import { useCatalogContext } from '@/features/catalog/store';
import {
  CheckoutScreen,
  DELIVERY_OUTSIDE_SERVICE_ZONE_CODE,
} from './CheckoutScreen';

const mockMutate = jest.fn();
let mockLocale: 'ar' | 'en' = 'en';
let mockQuoteError: ApiError | undefined;

const mockCanGoBack = jest.fn(() => true);

jest.mock('expo-router', () => ({
  router: {
    push: jest.fn(),
    back: jest.fn(),
    replace: jest.fn(),
    canGoBack: () => mockCanGoBack(),
  },
}));
jest.mock('expo-crypto', () => ({
  randomUUID: () => '123e4567-e89b-42d3-a456-426614174000',
}));
jest.mock('expo-location', () => ({
  Accuracy: { High: 5 },
  requestForegroundPermissionsAsync: jest.fn(),
  hasServicesEnabledAsync: jest.fn(),
  getCurrentPositionAsync: jest.fn(),
  reverseGeocodeAsync: jest.fn(),
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('./use-location-search', () => ({
  useLocationSearch: () => ({
    cityQuery: '',
    setCityQuery: jest.fn(),
    neighborhoodQuery: '',
    setNeighborhoodQuery: jest.fn(),
    cities: [],
    neighborhoods: [],
    cityLoading: false,
    neighborhoodLoading: false,
    retryCities: jest.fn(),
    retryNeighborhoods: jest.fn(),
  }),
}));
jest.mock('./canonical-location-resolution', () => ({
  resolveCanonicalLocation: jest.fn(async () => ({
    city: { id: 'abha-city', name: 'Abha', nameEn: 'Abha' },
    neighborhood: {
      id: 'abha-center',
      cityId: 'abha-city',
      name: 'City Center',
      nameEn: 'City Center',
    },
  })),
}));
jest.mock('@/features/catalog/use-outlets', () => ({
  useOutlets: () => ({ data: [{ id: 'outlet', nameEn: 'Luqma Abha' }] }),
}));
jest.mock('@/features/catalog/use-catalog', () => ({
  useCatalog: () => ({
    data: {
      items: [
        {
          item: { id: 'item', brandId: 'brand', displayNameEn: 'Server Wrap' },
          detail: {
            prices: [
              {
                outletId: 'outlet',
                salesChannelId: 'channel',
                price: '26',
                currency: 'SAR',
                status: 'ACTIVE',
              },
            ],
          },
        },
      ],
    },
  }),
}));
jest.mock('@tanstack/react-query', () => ({
  useQuery: (options: { queryKey: readonly unknown[] }) => {
    if (options.queryKey.includes('checkout-account')) {
      return {
        data: {
          addresses: [
            {
              id: 'address',
              label: 'Home',
              city: 'Abha',
              district: 'City Center',
              cityId: 'abha-city',
              neighborhoodId: 'abha-center',
              locationResolutionStatus: 'RESOLVED',
              addressLine: 'Street 1',
              latitude: 18.2164,
              longitude: 42.5053,
              defaultAddress: true,
            },
          ],
          profile: {
            id: 'customer',
            fullName: 'Customer',
            phone: '0500000000',
          },
        },
        isLoading: false,
        isError: false,
        refetch: jest.fn(),
      };
    }
    return {
      data: {
        subtotal: '26.0000',
        discountTotal: '2.6000',
        deliveryFee: '10.0000',
        taxTotal: '5.0100',
        taxRate: '0.15',
        grandTotal: '38.4100',
        currency: 'SAR',
        estimatedFulfillmentMinutes: 15,
        paymentMethods: ['CASH'],
        appliedOffers: [
          {
            id: 'offer-1',
            code: 'LUQMA_MEAL_28',
            titleEn: 'Luqma meal offer',
            titleAr: 'عرض وجبة لقمة',
            discountAmount: '2.6000',
            explanationEn: 'Applied Luqma meal offer for a 2.6000 discount',
            explanationAr: 'تم تطبيق عرض وجبة لقمة بخصم 2.6000',
          },
        ],
        lines: [
          {
            menuItemId: 'item',
            quantity: 1,
            unitPrice: '26.0000',
            totalPrice: '26.0000',
          },
        ],
      },
      isLoading: false,
      isFetching: false,
      isError: Boolean(mockQuoteError),
      error: mockQuoteError,
      refetch: jest.fn(),
    };
  },
  useMutation: () => ({ mutate: mockMutate, isPending: false }),
}));

describe('CheckoutScreen', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockCanGoBack.mockReturnValue(true);
    mockLocale = 'en';
    mockQuoteError = undefined;
    useCatalogContext.setState({ outletId: 'outlet', favorites: [] });
    useCartStore.setState({
      outletId: 'outlet',
      channel: 'MOBILE_PICKUP',
      lines: [{ key: 'line', menuItemId: 'item', quantity: 1, selections: [] }],
    });
    jest
      .mocked(Location.requestForegroundPermissionsAsync)
      .mockResolvedValue({ granted: true } as Awaited<
        ReturnType<typeof Location.requestForegroundPermissionsAsync>
      >);
    jest.mocked(Location.hasServicesEnabledAsync).mockResolvedValue(true);
    jest.mocked(Location.getCurrentPositionAsync).mockResolvedValue({
      coords: { latitude: 18.2234567, longitude: 42.5123456 },
    } as Awaited<ReturnType<typeof Location.getCurrentPositionAsync>>);
    jest.mocked(Location.reverseGeocodeAsync).mockResolvedValue([
      {
        city: 'Abha',
        district: 'Al Mahalah',
        street: 'King Fahd Road',
        streetNumber: '12',
        formattedAddress: '12 King Fahd Road',
      } as Location.LocationGeocodedAddress,
    ]);
  });

  it('renders the reference checkout hierarchy using server quote facts', () => {
    const screen = render(<CheckoutScreen />);
    expect(screen.getByText('Order Completion')).toBeTruthy();
    expect(screen.queryByText('Payment & order completion')).toBeNull();
    expect(screen.getByTestId('checkout-cart-button')).toHaveStyle({
      width: 57.6,
      height: 57.6,
    });
    expect(screen.getByTestId('checkout-return')).toHaveStyle({
      width: 48.6,
      height: 48.6,
      borderRadius: 24.3,
      marginRight: 12,
    });
    expect(screen.getByTestId('checkout-return-icon')).toHaveStyle({
      width: 35.1,
      height: 35.1,
      transform: [{ scaleX: -1 }],
    });
    expect(screen.getByTestId('checkout-title')).toHaveStyle({
      fontSize: 29.7,
    });
    expect(
      screen.getByTestId('fulfilment-delivery').props.accessibilityState
        .checked,
    ).toBe(true);
    expect(
      within(screen.getByTestId('fulfilment-pickup')).getByText('Pick up'),
    ).toBeTruthy();
    expect(screen.queryByTestId('delivery-location-picker')).toBeNull();
    expect(screen.getByTestId('add-address')).toBeTruthy();
    expect(screen.getByText('Home')).toBeTruthy();
    expect(screen.getByText('15 minutes')).toBeTruthy();
    expect(screen.getByText('Server Wrap')).toBeTruthy();
    expect(screen.getByText('38.4100')).toBeTruthy();
    expect(screen.getByText('VAT 15%')).toBeTruthy();
    expect(screen.getByText('5.0100')).toBeTruthy();
    expect(screen.getByTestId('checkout-tax-row')).toBeTruthy();
    expect(screen.getByText('Luqma meal offer')).toBeTruthy();
    expect(
      screen.getByText('Applied Luqma meal offer for a 2.6000 discount'),
    ).toBeTruthy();
    expect(screen.getByTestId('checkout-offer-offer-1')).toBeTruthy();
    expect(screen.getByText('Cash on receipt')).toBeTruthy();
    expect(screen.queryByText('Card number')).toBeNull();
    expect(
      screen.getByTestId('payment-cash').props.accessibilityState.checked,
    ).toBe(true);
    for (const testID of [
      'checkout-header',
      'checkout-fulfilment-tabs',
      'address-selector',
      'checkout-address-card',
      'checkout-city-row',
      'checkout-estimate-row',
      'checkout-order-line-line',
      'checkout-payment-tabs',
      'checkout-subtotal-row',
    ]) {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    }
  });

  it('shows the service-zone rejection from the backend in English and Arabic', () => {
    mockQuoteError = new ApiError(
      'VALIDATION',
      'You cannot complete the order because your delivery address is outside the service zone.',
      422,
      undefined,
      undefined,
      DELIVERY_OUTSIDE_SERVICE_ZONE_CODE,
    );
    const english = render(<CheckoutScreen />);
    expect(
      english.getByText(
        'You cannot complete the order because your delivery address is outside the service zone.',
      ),
    ).toBeTruthy();
    expect(
      english.queryByText(/The backend could not price this order/),
    ).toBeNull();
    expect(
      english.getByTestId('confirm-order').props.accessibilityState.disabled,
    ).toBe(true);
    english.unmount();

    mockLocale = 'ar';
    const arabic = render(<CheckoutScreen />);
    expect(
      arabic.getByText(
        'لا يمكنك إكمال الطلب لأن عنوان التوصيل الخاص بك خارج نطاق الخدمة.',
      ),
    ).toBeTruthy();
  });

  it('renders when the native runtime has no browser crypto global', () => {
    const cryptoDescriptor = Object.getOwnPropertyDescriptor(
      globalThis,
      'crypto',
    );
    Object.defineProperty(globalThis, 'crypto', {
      configurable: true,
      value: undefined,
    });

    try {
      const screen = render(<CheckoutScreen />);
      expect(screen.getByText('Order Completion')).toBeTruthy();
    } finally {
      if (cryptoDescriptor) {
        Object.defineProperty(globalThis, 'crypto', cryptoDescriptor);
      } else {
        delete (globalThis as { crypto?: Crypto })['crypto'];
      }
    }
  });

  it('edits quantity, exposes address selection, and blocks unsupported Mada', () => {
    const screen = render(<CheckoutScreen />);
    expect(
      StyleSheet.flatten(
        screen.getByTestId('checkout-quantity-line').props.style,
      ).flexDirection,
    ).toBe('row-reverse');
    expect(
      StyleSheet.flatten(
        screen.getByTestId('checkout-order-line-line').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    fireEvent.press(screen.getByLabelText('Increase quantity'));
    expect(useCartStore.getState().lines[0]?.quantity).toBe(2);

    fireEvent.press(screen.getByTestId('address-selector'));
    expect(screen.getByTestId('address-option-address')).toBeTruthy();

    fireEvent.press(screen.getByTestId('payment-mada'));
    expect(
      screen.getByText(
        'This payment method is not currently implemented. It is coming soon.',
      ),
    ).toBeTruthy();
    expect(
      screen.getByTestId('payment-cash').props.accessibilityState.checked,
    ).toBe(true);
    expect(screen.getByTestId('payment-mada').props.accessibilityState).toEqual(
      { checked: false, disabled: true },
    );
    expect(screen.queryByText('Card number')).toBeNull();
    expect(
      screen.getByTestId('confirm-order').props.accessibilityState.disabled,
    ).toBe(false);

    fireEvent.press(screen.getByTestId('confirm-order'));
    expect(mockMutate).toHaveBeenCalledTimes(1);
  });

  it('shows the real delivery picker in the address area and resolves the current GPS location', async () => {
    const screen = render(<CheckoutScreen />);

    fireEvent.press(screen.getByTestId('add-address'));
    expect(screen.getByTestId('delivery-location-picker')).toBeTruthy();
    expect(screen.getByTestId('delivery-location-map')).toBeTruthy();
    expect(screen.getByDisplayValue('Home')).toBeTruthy();

    fireEvent.press(screen.getByTestId('use-current-delivery-location'));

    await waitFor(() => {
      expect(screen.getByText('18.223457, 42.512346')).toBeTruthy();
      expect(screen.getByDisplayValue('12 King Fahd Road')).toBeTruthy();
    });
    expect(Location.getCurrentPositionAsync).toHaveBeenCalledWith({
      accuracy: Location.Accuracy.High,
    });
  });

  it('uses a dedicated playful address icon in the delivery selector', () => {
    const screen = render(<CheckoutScreen />);
    expect(screen.getByTestId('address-selector-icon')).toBeTruthy();
  });

  it('selects a map location without requesting GPS permission', async () => {
    const screen = render(<CheckoutScreen />);
    const selected = { latitude: 24.7136, longitude: 46.6753 };

    fireEvent.press(screen.getByTestId('add-address'));
    fireEvent(screen.getByTestId('delivery-location-map'), 'press', {
      nativeEvent: { coordinate: selected },
    });

    await waitFor(() =>
      expect(Location.reverseGeocodeAsync).toHaveBeenCalledWith(selected),
    );
    expect(Location.requestForegroundPermissionsAsync).not.toHaveBeenCalled();
    expect(Location.getCurrentPositionAsync).not.toHaveBeenCalled();
  });

  it('coalesces rapid map selections before reverse geocoding', async () => {
    const screen = render(<CheckoutScreen />);
    const first = { latitude: 24.7136, longitude: 46.6753 };
    const final = { latitude: 24.7142, longitude: 46.6761 };

    fireEvent.press(screen.getByTestId('add-address'));
    fireEvent(screen.getByTestId('delivery-location-map'), 'press', {
      nativeEvent: { coordinate: first },
    });
    fireEvent(screen.getByTestId('delivery-location-map'), 'press', {
      nativeEvent: { coordinate: final },
    });

    await waitFor(() =>
      expect(Location.reverseGeocodeAsync).toHaveBeenCalledWith(final),
    );
    expect(Location.reverseGeocodeAsync).toHaveBeenCalledTimes(1);
  });

  it('keeps manual map selection available when location permission is denied', async () => {
    jest
      .mocked(Location.requestForegroundPermissionsAsync)
      .mockResolvedValueOnce({ granted: false } as Awaited<
        ReturnType<typeof Location.requestForegroundPermissionsAsync>
      >);
    const screen = render(<CheckoutScreen />);
    fireEvent.press(screen.getByTestId('add-address'));
    fireEvent.press(screen.getByTestId('use-current-delivery-location'));

    expect(
      await screen.findByText(
        'Location permission was denied. Pick a point on the map or enable permission in settings.',
      ),
    ).toBeTruthy();
    expect(screen.getByTestId('delivery-location-map')).toBeTruthy();
  });

  it('keeps Arabic labels and navigation controls on their designed physical sides', () => {
    mockLocale = 'ar';
    const screen = render(<CheckoutScreen />);

    expect(
      StyleSheet.flatten(screen.getByTestId('checkout-header').props.style),
    ).toMatchObject({ flexDirection: 'row' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('checkout-fulfilment-tabs').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row' });
    expect(
      StyleSheet.flatten(screen.getByTestId('address-selector').props.style),
    ).toMatchObject({ flexDirection: 'row' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('checkout-payment-tabs').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row' });
    expect(screen.getByTestId('address-selector-label').props.children).toBe(
      'المنزل',
    );
    expect(
      StyleSheet.flatten(
        screen.getByTestId('address-selector-chevron-slot').props.style,
      ),
    ).toMatchObject({
      width: 34,
      height: 34,
      alignSelf: 'center',
      alignItems: 'center',
      justifyContent: 'center',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('address-selector-chevron').props.style,
      ),
    ).not.toMatchObject({ transform: [{ rotate: '180deg' }] });
    fireEvent.press(screen.getByTestId('address-selector'));
    expect(
      StyleSheet.flatten(
        screen.getByTestId('address-selector-chevron').props.style,
      ),
    ).toMatchObject({ transform: [{ rotate: '180deg' }] });
    expect(
      StyleSheet.flatten(screen.getByTestId('checkout-city-row').props.style),
    ).toMatchObject({
      flexDirection: 'row-reverse',
      justifyContent: 'flex-start',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('checkout-subtotal-row').props.style,
      ).flexDirection,
    ).toBe('row-reverse');
    expect(
      StyleSheet.flatten(
        screen.getByTestId('checkout-quantity-line').props.style,
      ).flexDirection,
    ).toBe('row-reverse');
    expect(
      StyleSheet.flatten(
        screen.getByTestId('checkout-order-line-line').props.style,
      ).flexDirection,
    ).toBe('row-reverse');
    [
      'المدينة:',
      'Abha',
      'ملخص الطلب:',
      'صنف',
      'طريقة الدفع:',
      'عرض وجبة لقمة',
      'تم تطبيق عرض وجبة لقمة بخصم 2.6000',
      'المجموع الفرعي',
    ].forEach((text) => {
      screen.getAllByText(text).forEach((node) => {
        expect(StyleSheet.flatten(node.props.style)).toMatchObject({
          textAlign: 'right',
          writingDirection: 'rtl',
        });
      });
    });

    fireEvent.press(screen.getByLabelText('زيادة الكمية'));
    expect(useCartStore.getState().lines[0]?.quantity).toBe(2);
    fireEvent.press(screen.getByLabelText('تقليل الكمية'));
    expect(useCartStore.getState().lines[0]?.quantity).toBe(1);
  });

  it('opens the location picker in a modal and disables the entire checkout canvas', () => {
    const screen = render(<CheckoutScreen />);

    expect(
      screen.getByTestId('checkout-canvas', { includeHiddenElements: true })
        .props,
    ).toMatchObject({
      accessibilityElementsHidden: false,
      importantForAccessibility: 'auto',
      pointerEvents: 'auto',
    });
    expect(screen.queryByTestId('delivery-location-picker')).toBeNull();

    fireEvent.press(screen.getByTestId('add-address'));

    expect(screen.getByTestId('delivery-location-picker')).toBeTruthy();
    expect(
      screen.getByTestId('checkout-canvas', { includeHiddenElements: true })
        .props,
    ).toMatchObject({
      accessibilityElementsHidden: true,
      importantForAccessibility: 'no-hide-descendants',
      pointerEvents: 'none',
    });

    fireEvent.press(screen.getByTestId('cancel-delivery-location'));

    expect(screen.queryByTestId('delivery-location-picker')).toBeNull();
    expect(screen.getByTestId('checkout-canvas').props).toMatchObject({
      accessibilityElementsHidden: false,
      importantForAccessibility: 'auto',
      pointerEvents: 'auto',
    });
  });

  it('locks modal scrolling while the user manually navigates the map', () => {
    const screen = render(<CheckoutScreen />);
    fireEvent.press(screen.getByTestId('add-address'));

    const mapSurface = screen.getByTestId(
      'delivery-location-map-gesture-surface',
    );
    expect(
      screen.getByTestId('delivery-location-modal-scroll').props.scrollEnabled,
    ).toBe(true);

    fireEvent(mapSurface, 'touchStart');
    expect(
      screen.getByTestId('delivery-location-modal-scroll').props.scrollEnabled,
    ).toBe(false);

    fireEvent(mapSurface, 'touchEnd');
    expect(
      screen.getByTestId('delivery-location-modal-scroll').props.scrollEnabled,
    ).toBe(true);
    expect(
      screen.getByTestId('checkout-canvas', { includeHiddenElements: true })
        .props.pointerEvents,
    ).toBe('none');
  });

  it('keeps the edit-address form scrollable inside the keyboard-visible area', () => {
    const screen = render(<CheckoutScreen />);
    fireEvent.press(screen.getByTestId('add-address'));

    const avoider = screen.getByTestId('delivery-location-keyboard-avoider');
    const scroll = screen.getByTestId('delivery-location-modal-scroll');
    expect(StyleSheet.flatten(avoider.props.style)).toMatchObject({ flex: 1 });
    expect(scroll.props.automaticallyAdjustKeyboardInsets).toBe(true);
    expect(scroll.props.keyboardShouldPersistTaps).toBe('handled');
    expect(scroll.props.nestedScrollEnabled).toBe(true);
    expect(scroll.props.scrollEnabled).toBe(true);
    expect(['interactive', 'on-drag']).toContain(
      scroll.props.keyboardDismissMode,
    );
    expect(
      StyleSheet.flatten(scroll.props.contentContainerStyle),
    ).toMatchObject({
      flexGrow: 1,
      paddingBottom: 32,
    });
  });

  it('lays out the English automatic-location action horizontally', () => {
    const screen = render(<CheckoutScreen />);
    fireEvent.press(screen.getByTestId('add-address'));

    expect(
      StyleSheet.flatten(
        screen.getByTestId('use-current-delivery-location').props.style,
      ),
    ).toMatchObject({
      minHeight: 88,
      overflow: 'hidden',
      direction: 'ltr',
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'center',
      gap: 8,
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('delivery-location-locate-icon').props.style,
      ),
    ).toMatchObject({ fontSize: 36, lineHeight: 38.4 });
    const locateLabel = screen.getByTestId('delivery-location-locate-label');
    expect(locateLabel.props.numberOfLines).toBe(1);
    expect(StyleSheet.flatten(locateLabel.props.style)).toMatchObject({
      width: 'auto',
      flexShrink: 1,
      fontSize: 15.3,
      lineHeight: 18.9,
      textAlign: 'left',
      writingDirection: 'ltr',
    });

    for (const buttonId of [
      'cancel-delivery-location',
      'save-delivery-location',
    ]) {
      expect(
        StyleSheet.flatten(screen.getByTestId(buttonId).props.style),
      ).toMatchObject({
        minHeight: 88,
        overflow: 'hidden',
        alignItems: 'center',
        justifyContent: 'center',
      });
    }
    for (const labelId of [
      'delivery-location-cancel-label',
      'delivery-location-save-label',
    ]) {
      const label = screen.getByTestId(labelId);
      expect(label.props.numberOfLines).toBe(2);
      expect(StyleSheet.flatten(label.props.style)).toMatchObject({
        width: '100%',
        flexShrink: 1,
        textAlign: 'center',
      });
    }
    expect(screen.getByTestId('delivery-location-cancel-icon')).toBeTruthy();
    expect(screen.getByTestId('delivery-location-save-icon')).toBeTruthy();
  });

  it('returns to the previous cart screen, or the cart route when history is empty', () => {
    const screen = render(<CheckoutScreen />);

    fireEvent.press(screen.getByTestId('checkout-return'));
    expect(router.back).toHaveBeenCalledTimes(1);
    expect(router.replace).not.toHaveBeenCalled();

    mockCanGoBack.mockReturnValue(false);
    fireEvent.press(screen.getByTestId('checkout-return'));
    expect(router.replace).toHaveBeenCalledWith('/cart');
  });
});
