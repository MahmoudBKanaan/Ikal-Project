import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { act, fireEvent, render, waitFor } from '@testing-library/react-native';
import * as Location from 'expo-location';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import { ProfileScreen } from './ProfileScreen';
import {
  allocateProfileImageFilename,
  PROFILE_IMAGE_COUNTER_KEY_PREFIX,
  profileImageFilename,
} from './profile-image-filename';
import { ProfileImageError } from './profile-image-errors';

const mockAddAddress = jest.fn();
const mockUpdateAddress = jest.fn();
const mockLocationSearch = {
  cityQuery: '',
  setCityQuery: jest.fn(),
  neighborhoodQuery: '',
  setNeighborhoodQuery: jest.fn(),
  cities: [{ id: 'abha-city', name: 'Abha', nameAr: 'ابها', nameEn: 'Abha' }],
  neighborhoods: [
    {
      id: 'abha-center',
      cityId: 'abha-city',
      name: 'City Center',
      nameAr: 'وسط المدينة',
      nameEn: 'City Center',
    },
  ],
  cityLoading: false,
  neighborhoodLoading: false,
  cityError: undefined as string | undefined,
  neighborhoodError: undefined as string | undefined,
  retryCities: jest.fn(),
  retryNeighborhoods: jest.fn(),
};
const mockAvatarUpload = jest.fn();
let mockAvatarUploadState: {
  isError: boolean;
  isPending: boolean;
  error?: unknown;
  data?: { profileImageUrl?: string };
} = { isError: false, isPending: false };
const mockMakeDefaultAddress = jest.fn();
const mockDeleteAddress = jest.fn();
let mockLocale: 'ar' | 'en' = 'en';
const mockSelectedAsset = {
  uri: 'file:///profile.jpg',
  fileName: 'profile.jpg',
  mimeType: 'image/jpeg',
  fileSize: 1024,
};
const mockProfileQueryResult: {
  data: null | {
    profile: {
      id: string;
      fullName: string;
      email: string;
      phone: string;
      profileImageUrl?: string;
      profileImageFileId?: string;
    };
    addresses: {
      id: string;
      label: string;
      city: string;
      district: string;
      cityId?: string;
      neighborhoodId?: string;
      cityAr?: string;
      cityEn?: string;
      districtAr?: string;
      districtEn?: string;
      addressLine: string;
      defaultAddress: boolean;
    }[];
    orders: {
      content: {
        id: string;
        status: string;
        grandTotal: string;
        currency: string;
        placedAt: string;
      }[];
    };
    addressesUnavailable: boolean;
    ordersUnavailable: boolean;
  };
  isLoading: boolean;
  isError: boolean;
} = {
  data: {
    profile: {
      id: 'customer-1',
      fullName: 'Ahmad Alotaibi',
      email: 'Ahmad@gmail.com',
      phone: '056 789 1122',
    },
    addresses: [
      {
        id: 'home',
        label: 'Home',
        city: 'Abha',
        district: 'Al Nakheel',
        cityId: 'abha-city',
        neighborhoodId: 'abha-nakheel',
        cityAr: 'ابها',
        cityEn: 'Abha',
        districtAr: 'النخيل',
        districtEn: 'Al Nakheel',
        addressLine: 'Street 1',
        defaultAddress: true,
      },
      {
        id: 'work',
        label: 'Work',
        city: 'Abha',
        district: 'Al Mahalah',
        cityId: 'abha-city',
        neighborhoodId: 'abha-mahalah',
        cityAr: 'ابها',
        cityEn: 'Abha',
        districtAr: 'المحالة',
        districtEn: 'Al Mahalah',
        addressLine: 'Street 2',
        defaultAddress: false,
      },
    ],
    orders: {
      content: [
        {
          id: 'LQ-532901',
          status: 'COMPLETED',
          grandTotal: '35.00',
          currency: 'SAR',
          placedAt: '2024-05-18T10:12:00Z',
        },
      ],
    },
    addressesUnavailable: false,
    ordersUnavailable: false,
  },
  isLoading: false,
  isError: false,
};

jest.mock('expo-router', () => ({
  router: { back: jest.fn(), push: jest.fn(), replace: jest.fn() },
}));
jest.mock('expo-image-picker', () => ({
  requestCameraPermissionsAsync: jest.fn(),
  requestMediaLibraryPermissionsAsync: jest.fn(),
  launchCameraAsync: jest.fn(),
  launchImageLibraryAsync: jest.fn(),
}));
jest.mock('expo-location', () => ({
  Accuracy: { High: 5 },
  requestForegroundPermissionsAsync: jest.fn(),
  hasServicesEnabledAsync: jest.fn(),
  getCurrentPositionAsync: jest.fn(),
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('./use-location-search', () => ({
  useLocationSearch: () => mockLocationSearch,
}));
jest.mock('@/shared/auth/session-store', () => ({ loadSession: jest.fn() }));
jest.mock('@tanstack/react-query', () => ({
  useQuery: () => mockProfileQueryResult,
  useMutation: (options?: { mutationFn?: { name?: string } }) => ({
    mutate: (value?: unknown) => {
      const name = options?.mutationFn?.name;
      if (name === 'updateDraftAddress') {
        mockUpdateAddress(value);
        return;
      }
      if (name === 'makeDefaultAddress') {
        mockMakeDefaultAddress(value);
        return;
      }
      if (name === 'deleteAddress') {
        mockDeleteAddress(value);
        return;
      }
      if (value === undefined) {
        mockAddAddress();
        return;
      }
      mockAvatarUpload(value);
    },
    isPending: mockAvatarUploadState.isPending,
    isError: mockAvatarUploadState.isError,
    error: mockAvatarUploadState.error,
    data: mockAvatarUploadState.data,
  }),
  useQueryClient: () => ({ invalidateQueries: jest.fn() }),
}));

describe('ProfileScreen', () => {
  beforeEach(async () => {
    await AsyncStorage.clear();
    mockLocale = 'en';
    mockAddAddress.mockClear();
    mockUpdateAddress.mockClear();
    mockAvatarUpload.mockClear();
    mockAvatarUploadState = { isError: false, isPending: false };
    mockMakeDefaultAddress.mockClear();
    mockDeleteAddress.mockClear();
    jest.mocked(router.push).mockClear();
    jest.mocked(router.replace).mockClear();
    jest.mocked(router.back).mockClear();
    jest.mocked(Location.requestForegroundPermissionsAsync).mockClear();
    jest.mocked(Location.hasServicesEnabledAsync).mockClear();
    jest.mocked(Location.getCurrentPositionAsync).mockClear();
    jest.mocked(Location.requestForegroundPermissionsAsync).mockResolvedValue({
      granted: true,
    } as never);
    jest.mocked(Location.hasServicesEnabledAsync).mockResolvedValue(true);
    jest.mocked(Location.getCurrentPositionAsync).mockResolvedValue({
      coords: { latitude: 18.2164123, longitude: 42.5053123 },
    } as never);
  });

  it('opens the cart from the profile header', () => {
    const screen = render(<ProfileScreen />);
    expect(screen.getByTestId('profile-cart-icon')).toHaveStyle({
      width: 55,
      height: 55,
    });
    expect(screen.getByTestId('profile-return-icon')).toHaveStyle({
      width: 50.6,
      height: 50.6,
      transform: [{ scaleX: -1 }],
    });
    fireEvent.press(screen.getByTestId('profile-cart-button'));
    expect(router.push).toHaveBeenCalledWith('/cart');
  });

  it('keeps saved addresses collapsed until requested and stacks full-width cards', () => {
    const screen = render(<ProfileScreen />);

    expect(screen.queryByTestId('profile-address-grid')).toBeNull();
    expect(screen.queryByTestId('address-card-home')).toBeNull();
    expect(screen.getByTestId('profile-address-summary').props.children).toBe(
      '2 saved addresses',
    );
    expect(
      screen.getByTestId('addresses-expand-toggle').props.accessibilityState,
    ).toEqual({ expanded: false });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-address-header-actions').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row', alignItems: 'center', gap: 9 });
    expect(
      screen.getByTestId('profile-address-header-actions').props.children,
    ).toHaveLength(2);
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-identity-card').props.style,
      ),
    ).toMatchObject({ minHeight: 170 });
    expect(
      StyleSheet.flatten(screen.getByTestId('profile-email-row').props.style),
    ).not.toHaveProperty('marginTop');
    expect(
      StyleSheet.flatten(screen.getByTestId('profile-phone-row').props.style),
    ).toMatchObject({ marginTop: 10 });

    fireEvent.press(screen.getByTestId('addresses-expand-toggle'));

    expect(
      screen.getByTestId('addresses-expand-toggle').props.accessibilityState,
    ).toEqual({ expanded: true });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-address-grid').props.style,
      ),
    ).toMatchObject({ width: '100%', flexDirection: 'column', gap: 12 });
    ['home', 'work'].forEach((addressId) => {
      expect(
        StyleSheet.flatten(
          screen.getByTestId(`address-card-${addressId}`).props.style,
        ),
      ).toMatchObject({ width: '100%', alignItems: 'stretch' });
    });
  });

  it('reverses every affected English profile row and preserves LTR text', () => {
    const screen = render(<ProfileScreen />);
    fireEvent.press(screen.getByTestId('addresses-expand-toggle'));

    [
      'profile-header',
      'profile-identity-card',
      'profile-identity-actions',
      'profile-email-row',
      'profile-phone-row',
      'profile-addresses-header',
      'profile-order-LQ-532901',
      'profile-order-total-LQ-532901',
    ].forEach((testID) => {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        direction: 'ltr',
        flexDirection: 'row-reverse',
      });
    });

    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-history-header').props.style,
      ),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row',
      justifyContent: 'flex-start',
    });
    expect(
      StyleSheet.flatten(screen.getByText('Saved addresses').props.style),
    ).toMatchObject({ textAlign: 'left' });
    expect(
      StyleSheet.flatten(screen.getByTestId('address-icon-home').props.style),
    ).toMatchObject({ width: 38, height: 38, flexShrink: 0 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('address-heading-home').props.style,
      ),
    ).toMatchObject({
      width: '100%',
      minHeight: 38,
      direction: 'ltr',
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
    });
    expect(
      screen.getByTestId('address-title-static-home').props.numberOfLines,
    ).toBe(1);
    fireEvent(screen.getByTestId('address-title-viewport-home'), 'layout', {
      nativeEvent: { layout: { width: 72 } },
    });
    fireEvent(screen.getByTestId('address-title-measure-home'), 'textLayout', {
      nativeEvent: { lines: [{ width: 240 }] },
    });
    expect(screen.getByTestId('address-title-marquee-home')).toBeTruthy();
    expect(
      screen.getByTestId('address-title-marquee-home').props.children,
    ).toHaveLength(2);
    expect(
      StyleSheet.flatten(screen.getByTestId('profile-email-text').props.style),
    ).not.toMatchObject({ writingDirection: 'rtl' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-identity-actions').props.style,
      ),
    ).toMatchObject({
      position: 'absolute',
      right: 14,
      bottom: 14,
      zIndex: 2,
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-name-viewport').props.style,
      ),
    ).toMatchObject({ width: '100%' });
    expect(
      StyleSheet.flatten(screen.getByTestId('profile-email-row').props.style),
    ).toMatchObject({ width: '100%' });
    expect(
      StyleSheet.flatten(screen.getByTestId('profile-phone-text').props.style),
    ).toMatchObject({ fontSize: 13.77 });
    expect(
      StyleSheet.flatten(screen.getByTestId('profile-phone-row').props.style),
    ).toMatchObject({ paddingRight: 94, marginTop: 10 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-address-grid').props.style,
      ),
    ).toMatchObject({ width: '100%', flexDirection: 'column' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('address-actions-home').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row', direction: 'ltr', gap: 8 });

    fireEvent.press(screen.getByTestId('add-address-toggle'));
    expect(
      StyleSheet.flatten(screen.getByTestId('address-gps-locator').props.style),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });

    const cameraButton = screen.getByLabelText('Change profile photo');
    expect(StyleSheet.flatten(cameraButton.props.style)).toMatchObject({
      right: 0,
    });
    fireEvent.press(cameraButton);
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-photo-source-options').props.style,
      ),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
  });

  it('keeps the English settings and contact actions above the identity card content', () => {
    const screen = render(<ProfileScreen />);

    fireEvent.press(screen.getByTestId('profile-settings-button'));
    expect(router.push).toHaveBeenCalledWith('/settings');

    fireEvent.press(screen.getByTestId('profile-contact-button'));
    expect(screen.getByTestId('support-modal-card')).toBeTruthy();
  });

  it('keeps every Arabic profile group in its existing physical order', () => {
    mockLocale = 'ar';
    const screen = render(<ProfileScreen />);
    fireEvent.press(screen.getByTestId('addresses-expand-toggle'));

    [
      'profile-header',
      'profile-identity-card',
      'profile-identity-actions',
      'profile-email-row',
      'profile-phone-row',
      'profile-addresses-header',
      'profile-order-LQ-532901',
      'profile-order-total-LQ-532901',
    ].forEach((testID) => {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        direction: 'ltr',
        flexDirection: 'row',
      });
    });

    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-history-header').props.style,
      ),
    ).toMatchObject({ justifyContent: 'flex-end' });
    expect(
      StyleSheet.flatten(screen.getByText('العناوين المحفوظة:').props.style),
    ).toMatchObject({ textAlign: 'right' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('address-heading-home').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row-reverse', direction: 'ltr' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('address-actions-home').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row-reverse', direction: 'ltr' });

    fireEvent.press(screen.getByTestId('add-address-toggle'));
    expect(
      StyleSheet.flatten(screen.getByTestId('address-gps-locator').props.style),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row',
    });

    const cameraButton = screen.getByLabelText('تغيير صورة الحساب');
    expect(StyleSheet.flatten(cameraButton.props.style)).toMatchObject({
      left: 0,
    });
    fireEvent.press(cameraButton);
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-photo-source-options').props.style,
      ),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
  });

  it('redirects the header return button to the menu page', () => {
    const screen = render(<ProfileScreen />);
    fireEvent.press(screen.getByTestId('profile-return'));
    expect(router.replace).toHaveBeenCalledWith('/menu');
    expect(router.back).not.toHaveBeenCalled();
  });

  it('renders the profile-photo camera glyph at the reduced size', () => {
    const screen = render(<ProfileScreen />);

    expect(
      StyleSheet.flatten(screen.getByTestId('profile-camera-icon').props.style),
    ).toMatchObject({ width: 24, height: 24 });
  });

  it('opens a Lugma-themed profile-photo source card and can cancel it', () => {
    const screen = render(<ProfileScreen />);

    fireEvent.press(screen.getByLabelText('Change profile photo'));
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-photo-source-card').props.style,
      ),
    ).toMatchObject({
      borderRadius: 34,
      backgroundColor: '#E4EEE8',
      alignItems: 'center',
    });
    expect(screen.getByText('Change profile photo')).toBeTruthy();
    expect(screen.getByText('Choose a photo source')).toBeTruthy();

    fireEvent.press(screen.getByTestId('profile-photo-source-cancel'));
    expect(screen.queryByTestId('profile-photo-source-card')).toBeNull();
  });

  it('keeps guests on profile until they choose to sign in', () => {
    const previous = mockProfileQueryResult.data;
    mockProfileQueryResult.data = null;
    const screen = render(<ProfileScreen />);

    expect(screen.getByTestId('guest-sign-in-card')).toBeTruthy();
    expect(router.push).not.toHaveBeenCalledWith('/auth');
    fireEvent.press(screen.getByTestId('guest-sign-in-button'));
    expect(router.push).toHaveBeenCalledWith('/auth');
    mockProfileQueryResult.data = previous;
  });

  it('requires city, neighborhood, and automatic GPS before creating an address', async () => {
    const screen = render(<ProfileScreen />);
    expect(screen.getAllByText('Ahmad Alotaibi')).toHaveLength(2);
    expect(screen.getByText(/LQ-532901/)).toBeTruthy();
    fireEvent.press(screen.getByTestId('add-address-toggle'));
    fireEvent.changeText(screen.getByTestId('address-label'), 'Work');
    expect(screen.getByTestId('address-district-input').props.editable).toBe(
      false,
    );
    fireEvent.changeText(screen.getByTestId('address-city-input'), 'Abha');
    fireEvent.press(screen.getByTestId('address-city-option-abha-city'));
    fireEvent.changeText(
      screen.getByTestId('address-district-input'),
      'Center',
    );
    fireEvent.press(screen.getByTestId('address-district-option-abha-center'));
    fireEvent.changeText(screen.getByTestId('address-addressLine'), 'Street 2');
    expect(
      screen.getByTestId('save-address').props.accessibilityState,
    ).toMatchObject({
      disabled: true,
    });
    expect(mockAddAddress).not.toHaveBeenCalled();

    fireEvent.press(screen.getByTestId('address-gps-locator'));
    await waitFor(() => {
      expect(screen.getByText('Automatic location captured')).toBeTruthy();
      expect(
        screen.getByTestId('save-address').props.accessibilityState,
      ).toMatchObject({ disabled: false });
    });
    fireEvent.press(screen.getByTestId('save-address'));
    expect(mockAddAddress).toHaveBeenCalledTimes(1);
    expect(Location.requestForegroundPermissionsAsync).toHaveBeenCalledTimes(1);
    expect(Location.hasServicesEnabledAsync).toHaveBeenCalledTimes(1);
    expect(Location.getCurrentPositionAsync).toHaveBeenCalledWith({
      accuracy: Location.Accuracy.High,
    });
  });

  it('restores saved selections but requires a fresh GPS capture when editing', async () => {
    const screen = render(<ProfileScreen />);
    fireEvent.press(screen.getByTestId('addresses-expand-toggle'));
    fireEvent.press(screen.getByTestId('address-edit-home'));
    expect(screen.getByTestId('address-city-selected').props.children).toBe(
      'Abha',
    );
    expect(screen.getByTestId('address-district-selected').props.children).toBe(
      'Al Nakheel',
    );
    expect(screen.getByDisplayValue('Home')).toBeTruthy();
    expect(
      screen.getByTestId('save-address').props.accessibilityState,
    ).toMatchObject({
      disabled: true,
    });
    fireEvent.press(screen.getByTestId('address-gps-locator'));
    await waitFor(() =>
      expect(
        screen.getByTestId('save-address').props.accessibilityState,
      ).toMatchObject({ disabled: false }),
    );
    fireEvent.press(screen.getByTestId('save-address'));
    expect(mockUpdateAddress).toHaveBeenCalledWith('home');
    expect(mockAddAddress).not.toHaveBeenCalled();
  });

  it('keeps address saving disabled when GPS permission is denied', async () => {
    jest
      .mocked(Location.requestForegroundPermissionsAsync)
      .mockResolvedValueOnce({
        granted: false,
      } as never);
    const screen = render(<ProfileScreen />);
    fireEvent.press(screen.getByTestId('addresses-expand-toggle'));
    fireEvent.press(screen.getByTestId('address-edit-home'));

    fireEvent.press(screen.getByTestId('address-gps-locator'));

    expect(
      await screen.findByText(
        'Location permission is required to save the address.',
      ),
    ).toBeTruthy();
    expect(
      screen.getByTestId('save-address').props.accessibilityState,
    ).toMatchObject({
      disabled: true,
    });
    fireEvent.press(screen.getByTestId('save-address'));
    expect(mockUpdateAddress).not.toHaveBeenCalled();
    expect(Location.getCurrentPositionAsync).not.toHaveBeenCalled();
  });

  it('keeps the Arabic identity card aligned and loops an overflowing name', () => {
    const profile = mockProfileQueryResult.data!.profile;
    const previousName = profile.fullName;
    mockLocale = 'ar';
    profile.fullName = 'عبدالرحمن بن محمد بن عبدالعزيز آل سعود الطويل جداً';

    const screen = render(<ProfileScreen />);
    const identity = screen.getByTestId('profile-identity-card');
    const children = identity.props.children as {
      props: { testID?: string };
    }[];
    expect(StyleSheet.flatten(identity.props.style)).toMatchObject({
      flexDirection: 'row',
      direction: 'ltr',
    });
    expect(children.map((child) => child.props.testID)).toEqual([
      'profile-identity-actions',
      'profile-identity-copy',
      'profile-avatar-wrap',
    ]);
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-identity-copy').props.style,
      ),
    ).toMatchObject({ alignItems: 'stretch' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-identity-actions').props.style,
      ),
    ).toMatchObject({
      width: 86,
      flexDirection: 'row',
      direction: 'ltr',
      alignItems: 'flex-end',
      justifyContent: 'flex-start',
      position: 'absolute',
      left: 14,
      bottom: 14,
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-name-viewport').props.style,
      ),
    ).toMatchObject({ width: '100%', overflow: 'hidden' });
    expect(
      StyleSheet.flatten(screen.getByTestId('profile-email-row').props.style),
    ).toMatchObject({
      width: '100%',
      flexDirection: 'row',
      direction: 'ltr',
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('profile-phone-row').props.style),
    ).toMatchObject({
      flexDirection: 'row',
      direction: 'ltr',
      paddingLeft: 94,
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('profile-phone-text').props.style),
    ).toMatchObject({ fontSize: 13.6 });
    expect(screen.getByTestId('profile-name-static').props.numberOfLines).toBe(
      1,
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('profile-name-static').props.style),
    ).toMatchObject({ textAlign: 'right', writingDirection: 'rtl' });

    fireEvent(screen.getByTestId('profile-name-viewport'), 'layout', {
      nativeEvent: { layout: { width: 190 } },
    });
    fireEvent(screen.getByTestId('profile-name-measure'), 'textLayout', {
      nativeEvent: { lines: [{ width: 520 }] },
    });

    expect(screen.getByTestId('profile-name-marquee')).toBeTruthy();
    expect(screen.getAllByText(profile.fullName)).toHaveLength(3);
    expect(
      StyleSheet.flatten(screen.getByText(profile.email).props.style),
    ).toMatchObject({ textAlign: 'right', writingDirection: 'rtl' });

    profile.fullName = previousName;
  });

  it('keeps the profile visible when order history is temporarily unavailable', () => {
    const previous = mockProfileQueryResult.data!.ordersUnavailable;
    mockProfileQueryResult.data!.ordersUnavailable = true;
    const screen = render(<ProfileScreen />);
    expect(screen.getAllByText('Ahmad Alotaibi')).toHaveLength(2);
    expect(screen.getByText('Order history could not be loaded.')).toBeTruthy();
    mockProfileQueryResult.data!.ordersUnavailable = previous;
  });

  it('offers camera or gallery and uploads the selected profile image', async () => {
    const picker = jest.requireMock<{
      requestCameraPermissionsAsync: jest.Mock;
      requestMediaLibraryPermissionsAsync: jest.Mock;
      launchCameraAsync: jest.Mock;
      launchImageLibraryAsync: jest.Mock;
    }>('expo-image-picker');
    picker.requestMediaLibraryPermissionsAsync.mockImplementation(async () => ({
      granted: true,
    }));
    picker.launchImageLibraryAsync.mockImplementation(async () => ({
      canceled: false,
      assets: [mockSelectedAsset],
    }));
    const screen = render(<ProfileScreen />);

    fireEvent.press(screen.getByLabelText('Change profile photo'));
    expect(screen.getByTestId('profile-photo-source-card')).toBeTruthy();
    expect(screen.getByText('Choose a photo source')).toBeTruthy();
    expect(screen.getByText('Camera')).toBeTruthy();
    expect(screen.getByText('Photo gallery')).toBeTruthy();
    await act(async () => {
      fireEvent.press(screen.getByTestId('profile-photo-gallery-option'));
      await Promise.resolve();
    });
    expect(screen.queryByTestId('profile-photo-source-card')).toBeNull();

    await waitFor(() =>
      expect(picker.requestMediaLibraryPermissionsAsync).toHaveBeenCalled(),
    );
    await waitFor(() =>
      expect(picker.launchImageLibraryAsync).toHaveBeenCalled(),
    );
    await waitFor(() =>
      expect(mockAvatarUpload).toHaveBeenCalledWith({
        ...mockSelectedAsset,
        uploadFilename: 'Ahmad_Alotaibi_01.jpg',
      }),
    );

    mockAvatarUpload.mockClear();
    picker.requestCameraPermissionsAsync.mockImplementation(async () => ({
      granted: true,
    }));
    picker.launchCameraAsync.mockImplementation(async () => ({
      canceled: false,
      assets: [mockSelectedAsset],
    }));
    fireEvent.press(screen.getByLabelText('Change profile photo'));
    expect(screen.getByTestId('profile-photo-source-card')).toBeTruthy();
    await act(async () => {
      fireEvent.press(screen.getByTestId('profile-photo-camera-option'));
      await Promise.resolve();
    });
    await waitFor(() =>
      expect(picker.requestCameraPermissionsAsync).toHaveBeenCalled(),
    );
    await waitFor(() => expect(picker.launchCameraAsync).toHaveBeenCalled());
    await waitFor(() =>
      expect(mockAvatarUpload).toHaveBeenCalledWith({
        ...mockSelectedAsset,
        uploadFilename: 'Ahmad_Alotaibi_02.jpg',
      }),
    );
  });

  it('renders the backend profile photo when a signed image URL is present', () => {
    const profile = mockProfileQueryResult.data!.profile;
    const previousUrl = profile.profileImageUrl;
    profile.profileImageUrl = 'https://storage.example.test/profile.jpg';
    profile.profileImageFileId = 'file-1';
    const screen = render(<ProfileScreen />);
    expect(screen.getByTestId('profile-avatar-image').props.source).toEqual({
      uri: 'https://storage.example.test/profile.jpg',
    });
    profile.profileImageUrl = previousUrl;
    delete profile.profileImageFileId;
  });

  it('previews the selected photo and shows a permission error without uploading', async () => {
    const picker = jest.requireMock<{
      requestMediaLibraryPermissionsAsync: jest.Mock;
      launchImageLibraryAsync: jest.Mock;
    }>('expo-image-picker');
    picker.requestMediaLibraryPermissionsAsync.mockReset();
    picker.launchImageLibraryAsync.mockReset();
    picker.requestMediaLibraryPermissionsAsync.mockImplementation(async () => ({
      granted: true,
    }));
    picker.launchImageLibraryAsync.mockImplementation(async () => ({
      canceled: false,
      assets: [mockSelectedAsset],
    }));
    const screen = render(<ProfileScreen />);
    fireEvent.press(screen.getByLabelText('Change profile photo'));
    await act(async () => {
      fireEvent.press(screen.getByTestId('profile-photo-gallery-option'));
      await Promise.resolve();
    });
    await waitFor(() =>
      expect(screen.getByTestId('profile-avatar-image').props.source).toEqual({
        uri: mockSelectedAsset.uri,
      }),
    );
    expect(mockAvatarUpload).toHaveBeenCalledWith({
      ...mockSelectedAsset,
      uploadFilename: 'Ahmad_Alotaibi_01.jpg',
    });

    mockAvatarUpload.mockClear();
    picker.requestMediaLibraryPermissionsAsync.mockImplementation(async () => ({
      granted: false,
    }));
    fireEvent.press(screen.getByLabelText('Change profile photo'));
    await act(async () => {
      fireEvent.press(screen.getByTestId('profile-photo-gallery-option'));
      await Promise.resolve();
    });
    await waitFor(() =>
      expect(
        screen.getByText('Permission is required to choose a profile photo.'),
      ).toBeTruthy(),
    );
    expect(picker.launchImageLibraryAsync).toHaveBeenCalledTimes(1);
    expect(mockAvatarUpload).not.toHaveBeenCalled();
  });

  it('rejects an unsupported image in a Luqma-themed message card before upload', async () => {
    const picker = jest.requireMock<{
      requestMediaLibraryPermissionsAsync: jest.Mock;
      launchImageLibraryAsync: jest.Mock;
    }>('expo-image-picker');
    picker.requestMediaLibraryPermissionsAsync.mockImplementation(async () => ({
      granted: true,
    }));
    picker.launchImageLibraryAsync.mockImplementation(async () => ({
      canceled: false,
      assets: [
        {
          uri: 'file:///profile.heic',
          fileName: 'profile.heic',
          mimeType: 'image/heic',
          fileSize: 1024,
        },
      ],
    }));
    const screen = render(<ProfileScreen />);

    fireEvent.press(screen.getByLabelText('Change profile photo'));
    await act(async () => {
      fireEvent.press(screen.getByTestId('profile-photo-gallery-option'));
      await Promise.resolve();
    });

    await waitFor(() =>
      expect(
        screen.getByText(
          'This file type is not accepted. Choose a JPEG, PNG, or WebP image.',
        ),
      ).toBeTruthy(),
    );
    expect(mockAvatarUpload).not.toHaveBeenCalled();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('profile-image-message-card').props.style,
      ),
    ).toMatchObject({
      borderRadius: 22,
      backgroundColor: '#EAF2ED',
      minHeight: 58,
    });
  });

  it('shows a localized storage-upload failure instead of a generic message', () => {
    mockAvatarUploadState = {
      isError: true,
      isPending: false,
      error: new ProfileImageError(
        'STORAGE_UPLOAD_FAILED',
        'stored',
        'HTTP_500',
      ),
    };
    const screen = render(<ProfileScreen />);
    expect(
      screen.getByText(
        'The photo could not be stored. Check your connection and try again.',
      ),
    ).toBeTruthy();
    expect(
      screen.queryByText('The profile photo could not be updated. Try again.'),
    ).toBeNull();
  });

  it('shows the Arabic session-expired copy when the upload mutation fails', () => {
    mockLocale = 'ar';
    mockAvatarUploadState = {
      isError: true,
      isPending: false,
      error: new ProfileImageError('AUTH_EXPIRED', 'auth', 'UNAUTHORIZED'),
    };
    const screen = render(<ProfileScreen />);
    expect(
      screen.getByText(
        'انتهت صلاحية الجلسة. سجّل الدخول مرة أخرى لتحديث صورة الحساب.',
      ),
    ).toBeTruthy();
  });

  it('renders the newly uploaded signed image after a successful refresh', () => {
    mockAvatarUploadState = {
      isError: false,
      isPending: false,
      data: {
        profileImageUrl: 'https://storage.example.test/new-profile.jpg',
      },
    };
    const screen = render(<ProfileScreen />);
    expect(screen.getByTestId('profile-avatar-image').props.source).toEqual({
      uri: 'https://storage.example.test/new-profile.jpg',
    });
  });

  it('lets the customer set another saved address as the default', () => {
    const screen = render(<ProfileScreen />);
    fireEvent.press(screen.getByTestId('addresses-expand-toggle'));

    expect(screen.getByTestId('address-default-badge-home')).toBeTruthy();
    expect(screen.queryByTestId('address-set-default-home')).toBeNull();
    expect(screen.getByText('Default')).toBeTruthy();
    expect(screen.getByText('Set default')).toBeTruthy();

    ['home', 'work'].forEach((addressId) => {
      const actions = screen.getByTestId(`address-actions-${addressId}`);
      expect(StyleSheet.flatten(actions.props.style)).toMatchObject({
        width: '100%',
        flexDirection: 'row',
        direction: 'ltr',
        gap: 8,
      });
      expect(actions.props.children).toHaveLength(3);
    });

    fireEvent.press(screen.getByTestId('address-set-default-work'));
    expect(mockMakeDefaultAddress).toHaveBeenCalledWith('work');
    expect(mockDeleteAddress).not.toHaveBeenCalled();
    expect(mockAvatarUpload).not.toHaveBeenCalled();
  });

  it('asks for confirmation before deleting a saved address', () => {
    const screen = render(<ProfileScreen />);
    fireEvent.press(screen.getByTestId('addresses-expand-toggle'));

    fireEvent.press(screen.getByTestId('address-delete-home'));
    expect(screen.getByTestId('address-delete-card')).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('address-delete-card').props.style),
    ).toMatchObject({
      backgroundColor: '#EAF2ED',
      borderRadius: 34,
      paddingHorizontal: 24,
      elevation: 12,
    });
    expect(screen.getByText('Delete the Home address?')).toBeTruthy();
    expect(
      screen.getByText(
        'This address will no longer be available for new orders.',
      ),
    ).toBeTruthy();
    expect(screen.getByTestId('address-delete-actions')).toBeTruthy();

    fireEvent.press(screen.getByTestId('address-delete-cancel'));
    expect(screen.queryByTestId('address-delete-card')).toBeNull();
    expect(mockDeleteAddress).not.toHaveBeenCalled();

    fireEvent.press(screen.getByTestId('address-delete-home'));
    fireEvent.press(screen.getByTestId('address-delete-confirm'));
    expect(mockDeleteAddress).toHaveBeenCalledWith('home');
    expect(mockMakeDefaultAddress).not.toHaveBeenCalled();
    expect(mockAvatarUpload).not.toHaveBeenCalled();
  });

  it('labels address default and delete actions in Arabic', () => {
    mockLocale = 'ar';
    const screen = render(<ProfileScreen />);
    fireEvent.press(screen.getByTestId('addresses-expand-toggle'));

    expect(screen.getByText('افتراضي')).toBeTruthy();
    expect(screen.getByText('تعيين كافتراضي')).toBeTruthy();
    expect(screen.getAllByText('حذف')).toHaveLength(2);
    expect(
      StyleSheet.flatten(
        screen.getByTestId('address-actions-work').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row-reverse', direction: 'ltr' });

    fireEvent.press(screen.getByTestId('address-delete-work'));
    expect(screen.getByText('هل تريد حذف عنوان Work؟')).toBeTruthy();
    expect(screen.getByText('تأكيد الحذف')).toBeTruthy();
  });

  it('builds safe backend-compatible image names from English and Arabic names', () => {
    expect(profileImageFilename('Ahmad Alotaibi', '1', 'image/jpeg')).toBe(
      'Ahmad_Alotaibi_01.jpg',
    );
    expect(profileImageFilename('أحمد / العتيبي', '2', 'image/png')).toBe(
      'أحمد_العتيبي_02.png',
    );
  });

  it('persists independent, unlimited, collision-safe counters per customer', async () => {
    await expect(
      Promise.all([
        allocateProfileImageFilename('customer-1', 'Ahmad', 'image/jpeg'),
        allocateProfileImageFilename('customer-1', 'Ahmad', 'image/jpeg'),
      ]),
    ).resolves.toEqual(['Ahmad_01.jpg', 'Ahmad_02.jpg']);
    await expect(
      allocateProfileImageFilename('customer-2', 'Fatimah', 'image/webp'),
    ).resolves.toBe('Fatimah_01.webp');

    await AsyncStorage.setItem(
      `${PROFILE_IMAGE_COUNTER_KEY_PREFIX}customer-1`,
      '99',
    );
    await expect(
      allocateProfileImageFilename('customer-1', 'Ahmad', 'image/png'),
    ).resolves.toBe('Ahmad_100.png');
  });
});
