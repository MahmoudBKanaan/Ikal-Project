import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { MenuScreen } from './MenuScreen';
import { useCatalogContext } from './store';
import { useCartStore } from '@/features/cart/store';

jest.mock('expo-router', () => ({ router: { push: jest.fn(), replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
jest.mock('./use-catalog', () => ({ useCatalog: () => ({
  data: { outletIds: ['outlet'], categories: [{ id: 'cat', nameEn: 'Meals' }], items: [{ item: { id: 'item', menuCategoryId: 'cat', displayNameEn: 'Server Meal', estimatedPrepMinutes: 12 }, detail: { prices: [{ outletId: 'outlet', price: '26', currency: 'SAR', status: 'ACTIVE' }] } }] },
  isLoading: false, isError: false, refetch: jest.fn(),
}) }));

describe('MenuScreen', () => {
  beforeEach(() => { useCatalogContext.setState({ outletId: 'outlet', favorites: [] }); useCartStore.setState({ outletId: 'outlet', channel: 'MOBILE_PICKUP', lines: [] }); });
  it('filters real menu results and exposes sort/filter controls', () => {
    const screen = render(<MenuScreen />);
    expect(screen.getByText('Server Meal')).toBeTruthy();
    fireEvent.press(screen.getByTestId('menu-filter'));
    expect(screen.getByTestId('filter-panel')).toBeTruthy();
    fireEvent.press(screen.getByTestId('menu-sort'));
    expect(screen.getByTestId('sort-panel')).toBeTruthy();
    fireEvent.changeText(screen.getByTestId('menu-search'), 'missing');
    expect(screen.getByText('No matching items.')).toBeTruthy();
  });
});
