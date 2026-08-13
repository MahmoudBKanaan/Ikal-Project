import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { getTitleMarqueeRange } from './CatalogCard';
import { MenuScreen } from './MenuScreen';
import { useCatalogContext } from './store';
import { useCartStore } from '@/features/cart/store';

let mockCategoryId: string | undefined;
jest.mock('expo-router', () => ({ router: { push: jest.fn(), replace: jest.fn() }, useLocalSearchParams: () => ({ categoryId: mockCategoryId }) }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
jest.mock('./use-catalog', () => ({ useCatalog: () => ({
  data: { outletIds: ['outlet'], categories: [{ id: 'cat', nameEn: 'Meals' }, { id: 'other', nameEn: 'Desserts' }], items: [{ item: { id: 'item', menuCategoryId: 'cat', displayNameEn: 'Server Meal', estimatedPrepMinutes: 12 }, detail: { prices: [{ outletId: 'outlet', price: '26', currency: 'SAR', status: 'ACTIVE' }] } }, { item: { id: 'other-item', menuCategoryId: 'other', displayNameEn: 'Other Meal', estimatedPrepMinutes: 8 }, detail: { prices: [{ outletId: 'outlet', price: '18', currency: 'SAR', status: 'ACTIVE' }] } }] },
  isLoading: false, isError: false, refetch: jest.fn(),
}) }));

describe('MenuScreen', () => {
  beforeEach(() => { mockCategoryId = undefined; useCatalogContext.setState({ outletId: 'outlet', favorites: [] }); useCartStore.setState({ outletId: 'outlet', channel: 'MOBILE_PICKUP', lines: [] }); });
  it('filters real menu results and exposes sort/filter controls', () => {
    const screen = render(<MenuScreen />);
    expect(screen.getAllByText('Server Meal').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Server Meal').some(node => StyleSheet.flatten(node.props.style).fontSize === 42)).toBe(true);
    fireEvent(screen.getByTestId('catalog-title-item'), 'layout', { nativeEvent: { layout: { width: 120 } } });
    fireEvent(screen.getByTestId('catalog-title-measure-item'), 'layout', { nativeEvent: { layout: { width: 260 } } });
    expect(screen.getByTestId('catalog-title-track-item')).toBeTruthy();
    fireEvent.press(screen.getByTestId('menu-filter'));
    expect(screen.getByTestId('filter-panel')).toBeTruthy();
    fireEvent.press(screen.getByTestId('menu-sort'));
    expect(screen.getByTestId('sort-panel')).toBeTruthy();
    fireEvent.changeText(screen.getByTestId('menu-search'), 'missing');
    expect(screen.getByText('No matching items.')).toBeTruthy();
  });
  it('starts filtered when opened from a home category', () => {
    mockCategoryId = 'cat';
    const screen = render(<MenuScreen />);
    expect(screen.getAllByText('Server Meal').length).toBeGreaterThan(0);
    expect(screen.getByTestId('menu-catalog-list').props).toMatchObject({ initialNumToRender: 6, maxToRenderPerBatch: 6, windowSize: 5, removeClippedSubviews: true });
    expect(screen.queryByText('Other Meal')).toBeNull();
  });
  it('loops English titles right-to-left and Arabic titles left-to-right', () => {
    expect(getTitleMarqueeRange(250, false)).toEqual({ start: 0, end: -250 });
    expect(getTitleMarqueeRange(250, true)).toEqual({ start: -250, end: 0 });
  });
});
