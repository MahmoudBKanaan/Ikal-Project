import { describe, expect, it, jest } from '@jest/globals';
import { act, fireEvent, render, waitFor } from '@testing-library/react-native';
import { Alert } from 'react-native';
import { ProfileScreen } from './ProfileScreen';

const mockAddAddress = jest.fn();
const mockAvatarUpload = jest.fn();
const mockSelectedAsset = {
  uri: 'file:///profile.jpg',
  fileName: 'profile.jpg',
  mimeType: 'image/jpeg',
  fileSize: 1024,
};
const mockProfileQueryResult = {
  data: {
    profile: {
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
        addressLine: 'Street 1',
        defaultAddress: true,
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
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
jest.mock('@/shared/auth/session-store', () => ({ loadSession: jest.fn() }));
jest.mock('@tanstack/react-query', () => ({
  useQuery: () => mockProfileQueryResult,
  useMutation: () => ({
    mutate: (value?: unknown) =>
      value === undefined ? mockAddAddress() : mockAvatarUpload(value),
    isPending: false,
    isError: false,
  }),
  useQueryClient: () => ({ invalidateQueries: jest.fn() }),
}));

describe('ProfileScreen', () => {
  it('renders live account data and validates the add-address form', () => {
    const screen = render(<ProfileScreen />);
    expect(screen.getByText('Ahmad Alotaibi')).toBeTruthy();
    expect(screen.getByText(/LQ-532901/)).toBeTruthy();
    fireEvent.press(screen.getByTestId('add-address-toggle'));
    fireEvent.changeText(screen.getByTestId('address-label'), 'Work');
    fireEvent.changeText(screen.getByTestId('address-city'), 'Abha');
    fireEvent.changeText(screen.getByTestId('address-district'), 'Al Mahalah');
    fireEvent.changeText(screen.getByTestId('address-addressLine'), 'Street 2');
    fireEvent.press(screen.getByTestId('save-address'));
    expect(mockAddAddress).toHaveBeenCalledTimes(1);
  });

  it('keeps the profile visible when order history is temporarily unavailable', () => {
    const previous = mockProfileQueryResult.data.ordersUnavailable;
    mockProfileQueryResult.data.ordersUnavailable = true;
    const screen = render(<ProfileScreen />);
    expect(screen.getByText('Ahmad Alotaibi')).toBeTruthy();
    expect(screen.getByText('Order history could not be loaded.')).toBeTruthy();
    mockProfileQueryResult.data.ordersUnavailable = previous;
  });

  it('offers camera or gallery and uploads the selected profile image', async () => {
    const picker = jest.requireMock<{
      requestMediaLibraryPermissionsAsync: jest.Mock;
      launchImageLibraryAsync: jest.Mock;
    }>('expo-image-picker');
    picker.requestMediaLibraryPermissionsAsync.mockImplementation(async () => ({
      granted: true,
    }));
    picker.launchImageLibraryAsync.mockImplementation(async () => ({
      canceled: false,
      assets: [mockSelectedAsset],
    }));
    const alert = jest.spyOn(Alert, 'alert').mockImplementation(jest.fn());
    const screen = render(<ProfileScreen />);

    fireEvent.press(screen.getByLabelText('Change profile photo'));
    const buttons = alert.mock.calls[0]?.[2];
    expect(buttons?.map((button) => button.text)).toEqual([
      'Camera',
      'Photo gallery',
      'Cancel',
    ]);
    await act(async () => {
      buttons?.[1]?.onPress?.();
      await Promise.resolve();
    });

    await waitFor(() =>
      expect(picker.requestMediaLibraryPermissionsAsync).toHaveBeenCalled(),
    );
    await waitFor(() =>
      expect(picker.launchImageLibraryAsync).toHaveBeenCalled(),
    );
    await waitFor(() =>
      expect(mockAvatarUpload).toHaveBeenCalledWith(mockSelectedAsset),
    );
    alert.mockRestore();
  });
});
