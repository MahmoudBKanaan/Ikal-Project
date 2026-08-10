import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import { HomeScreen } from './HomeScreen';
import { useCatalogContext } from './store';
import { useCartStore } from '@/features/cart/store';

jest.mock('expo-router', () => ({ router: { push: jest.fn(), replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
jest.mock('./use-catalog', () => ({ useCatalog: () => ({
  data: { outletIds: ['outlet'], categories: [{ id: 'cat', nameEn: 'Meals' }], items: [{ item: { id: 'item', menuCategoryId: 'cat', displayNameEn: 'Server Meal', estimatedPrepMinutes: 12 }, detail: { prices: [{ outletId: 'outlet', price: '26', currency: 'SAR', status: 'ACTIVE' }] } }] },
  isLoading: false, isError: false, refetch: jest.fn(),
}) }));

describe('HomeScreen', () => {
  beforeEach(() => { useCatalogContext.setState({ outletId: 'outlet', favorites: [] }); useCartStore.setState({ outletId: 'outlet', channel: 'MOBILE_PICKUP', lines: [] }); });
  it('renders backend data, searches it, and adds a draft cart line', async () => {
    const screen = render(<HomeScreen />);
    expect(screen.getAllByText('Server Meal').length).toBeGreaterThan(0);
    fireEvent.press(screen.getAllByLabelText('increase')[0]!);
    await waitFor(() => expect(useCartStore.getState().lines[0]?.quantity).toBe(1));
    expect(screen.getByTestId('cart-summary')).toBeTruthy();
    fireEvent.changeText(screen.getByTestId('catalog-search'), 'missing');
    expect(screen.getByText('No matching items.')).toBeTruthy();
  });
});
