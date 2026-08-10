import { describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { ProfileScreen } from './ProfileScreen';

const mockAddAddress = jest.fn();

jest.mock('expo-router', () => ({ router: { back: jest.fn(), push: jest.fn(), replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
jest.mock('@/shared/auth/session-store', () => ({ loadSession: jest.fn() }));
jest.mock('@tanstack/react-query', () => ({
  useQuery: () => ({ data: {
    profile: { fullName: 'Ahmad Alotaibi', email: 'Ahmad@gmail.com', phone: '056 789 1122' },
    addresses: [{ id: 'home', label: 'Home', city: 'Abha', district: 'Al Nakheel', addressLine: 'Street 1', defaultAddress: true }],
    orders: { content: [{ id: 'LQ-532901', status: 'COMPLETED', grandTotal: '35.00', currency: 'SAR', placedAt: '2024-05-18T10:12:00Z' }] },
  }, isLoading: false, isError: false }),
  useMutation: () => ({ mutate: mockAddAddress, isPending: false, isError: false }),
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
});
