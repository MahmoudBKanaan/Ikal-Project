import { describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { OrderDetailScreen } from './OrderDetailScreen';

const mockCancel = jest.fn();
const order = {
  id: 'LQ-532901', status: 'PLACED', orderType: 'DELIVERY', outletId: 'outlet-1', customerNote: 'Home: Abha', placedAt: '2024-05-18T10:12:00Z',
  subtotal: '100.00', discountTotal: '10.00', deliveryFee: '15.00', taxTotal: '0.00', grandTotal: '105.00', currency: 'SAR',
  items: [{ id: 'line-1', menuItemId: 'item', nameEn: 'Grilled chicken wrap', nameAr: 'راب دجاج مشوي', quantity: 1, totalPrice: '35.00' }],
};

jest.mock('expo-router', () => ({ router: { back: jest.fn(), push: jest.fn() }, useLocalSearchParams: () => ({ id: 'LQ-532901' }) }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
jest.mock('@/features/catalog/use-catalog', () => ({ useCatalog: () => ({ data: { items: [] } }) }));
jest.mock('@tanstack/react-query', () => ({
  useQuery: ({ queryKey }: { queryKey: string[] }) => queryKey[2] === 'order' ? { data: order, isLoading: false, isError: false } : { data: undefined },
  useMutation: () => ({ mutate: mockCancel, isPending: false, isError: false }),
  useQueryClient: () => ({ invalidateQueries: jest.fn() }),
}));

describe('OrderDetailScreen', () => {
  it('renders server totals and sends cancellation through the mutation', () => {
    const screen = render(<OrderDetailScreen />);
    expect(screen.getByText('Grilled chicken wrap')).toBeTruthy();
    expect(screen.getByText('105.00 SAR')).toBeTruthy();
    expect(screen.getByText(/Payment detail is not published/)).toBeTruthy();
    fireEvent.press(screen.getByTestId('cancel-order'));
    expect(mockCancel).toHaveBeenCalledTimes(1);
  });
});
