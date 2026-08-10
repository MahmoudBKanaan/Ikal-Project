import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { useCartStore } from '@/features/cart/store';
import { useCatalogContext } from '@/features/catalog/store';
import { PaymentConfirmationScreen } from './PaymentConfirmationScreen';

const mockMutate = jest.fn();

jest.mock('expo-router', () => ({
  router: { back: jest.fn(), replace: jest.fn() },
  useLocalSearchParams: () => ({ fulfilment: 'DELIVERY', addressId: 'address' }),
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
jest.mock('@/shared/auth/session-store', () => ({ loadSession: jest.fn() }));
jest.mock('@tanstack/react-query', () => ({
  useQuery: () => ({ data: [{ id: 'address', label: 'Home', city: 'Abha', district: 'Al Nakheel', addressLine: 'Street 1' }] }),
  useMutation: () => ({ mutate: mockMutate, isPending: false }),
}));
jest.mock('@/features/catalog/use-catalog', () => ({ useCatalog: () => ({ data: { items: [{ item: { id: 'item', brandId: 'brand', displayNameEn: 'Server Wrap' }, detail: { prices: [{ outletId: 'outlet', salesChannelId: 'channel', price: '26', currency: 'SAR', status: 'ACTIVE' }] } }] } }) }));

describe('PaymentConfirmationScreen', () => {
  beforeEach(() => {
    mockMutate.mockClear();
    useCatalogContext.setState({ outletId: 'outlet', favorites: [] });
    useCartStore.setState({ outletId: 'outlet', channel: 'MOBILE_DELIVERY', lines: [{ key: 'line', menuItemId: 'item', quantity: 1, selections: [] }] });
  });

  it('submits cash orders but keeps unsupported card payment disabled', () => {
    const screen = render(<PaymentConfirmationScreen />);
    expect(screen.getByText('26.00 SAR')).toBeTruthy();
    fireEvent.press(screen.getByTestId('payment-mada'));
    expect(screen.getByText(/hosted payment session/)).toBeTruthy();
    expect(screen.getByTestId('confirm-order').props.accessibilityState?.disabled ?? screen.getByTestId('confirm-order').props.disabled).toBeTruthy();
    fireEvent.press(screen.getByTestId('payment-cash'));
    fireEvent.press(screen.getByTestId('confirm-order'));
    expect(mockMutate).toHaveBeenCalledTimes(1);
  });
});
