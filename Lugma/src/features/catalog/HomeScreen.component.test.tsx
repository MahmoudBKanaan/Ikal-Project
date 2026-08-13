import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import {
  getCategoryIconIndex,
  getHeroIndex,
  getHeroInitialOffset,
  getLoopedOffset,
  HomeScreen,
} from './HomeScreen';
import { useCatalogContext } from './store';
import { useCartStore } from '@/features/cart/store';

jest.mock('expo-router', () => ({
  router: { push: jest.fn(), replace: jest.fn() },
}));
let mockLocale = 'en';
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('./use-outlets', () => ({
  useOutlets: () => ({
    data: [
      {
        id: 'outlet',
        nameEn: 'Riyadh Flagship',
        nameAr: 'فرع الرياض',
        displayName: 'Riyadh Flagship',
        outletType: 'PHYSICAL_BRANCH',
        isDefault: true,
      },
    ],
    isLoading: false,
    isError: false,
    refetch: jest.fn(),
  }),
}));
jest.mock('./use-catalog', () => ({
  useCatalog: () => ({
    data: {
      outletIds: ['outlet'],
      categories: [{ id: 'cat', nameEn: 'Meals' }],
      items: [
        {
          item: {
            id: 'item',
            menuCategoryId: 'cat',
            displayNameEn: 'Server Meal',
            estimatedPrepMinutes: 12,
            imageFileId: '/catalog/luqma/images/01.webp',
          },
          detail: {
            prices: [
              {
                outletId: 'outlet',
                price: '26',
                currency: 'SAR',
                status: 'ACTIVE',
              },
            ],
          },
        },
      ],
    },
    isLoading: false,
    isError: false,
    refetch: jest.fn(),
  }),
}));

describe('HomeScreen', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockLocale = 'en';
    useCatalogContext.setState({ outletId: 'outlet', favorites: [] });
    useCartStore.setState({
      outletId: 'outlet',
      channel: 'MOBILE_PICKUP',
      lines: [],
    });
  });
  it('renders backend data, searches it, and adds a draft cart line', async () => {
    const screen = render(<HomeScreen />);
    expect(screen.getAllByText('Server Meal').length).toBeGreaterThan(0);
    expect(screen.getAllByTestId('catalog-image-item')[0]?.props).toMatchObject(
      { resizeMethod: 'resize' },
    );
    fireEvent.press(screen.getAllByLabelText('increase')[0]!);
    await waitFor(() =>
      expect(useCartStore.getState().lines[0]?.quantity).toBe(1),
    );
    fireEvent.changeText(screen.getByTestId('catalog-search'), 'missing');
    expect(screen.getByText('No matching items.')).toBeTruthy();
  });
  it('uses the backend default as the current branch and cart context when none is selected', async () => {
    useCatalogContext.setState({ outletId: undefined });
    useCartStore.setState({
      outletId: undefined,
      channel: 'MOBILE_DELIVERY',
      lines: [],
    });
    render(<HomeScreen />);
    await waitFor(() =>
      expect(useCatalogContext.getState().outletId).toBe('outlet'),
    );
    expect(useCartStore.getState()).toMatchObject({
      outletId: 'outlet',
      channel: 'MOBILE_PICKUP',
    });
  });
  it('lays out the Arabic offers and indicators from right to left without clipping the hero shadow', () => {
    mockLocale = 'ar';
    const screen = render(<HomeScreen />);
    const carousel = screen.getByTestId('home-offer-carousel');
    const indicators = screen.getByTestId('home-offer-indicators');
    const firstOffer = screen.getByTestId('home-offer-0');
    const categoryCarousel = screen.getByTestId('home-category-carousel');
    const mostOrderedCarousel = screen.getByTestId(
      'home-most-ordered-carousel',
    );
    const fastestCarousel = screen.getByTestId('home-fastest-carousel');

    expect(StyleSheet.flatten(carousel.props.style)).toMatchObject({
      direction: 'rtl',
      overflow: 'visible',
    });
    expect(
      StyleSheet.flatten(carousel.props.contentContainerStyle),
    ).toMatchObject({ direction: 'rtl', paddingBottom: 18 });
    expect(StyleSheet.flatten(indicators.props.style)).toMatchObject({
      flexDirection: 'row-reverse',
    });
    expect(carousel.props).toMatchObject({
      bounces: false,
      overScrollMode: 'never',
      disableIntervalMomentum: true,
    });
    expect(StyleSheet.flatten(firstOffer.props.style)).toMatchObject({
      overflow: 'visible',
      elevation: 10,
      shadowOpacity: 0.33,
    });
    expect(
      StyleSheet.flatten(firstOffer.props.style).transform,
    ).toBeUndefined();
    expect(StyleSheet.flatten(firstOffer.props.style).aspectRatio).toBeCloseTo(
      2048 / 946,
    );
    expect(screen.getByTestId('home-offer-image-0').props.resizeMode).toBe(
      'cover',
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('home-offer-1').props.style)
        .transform,
    ).toBeUndefined();
    for (const horizontalScroller of [
      categoryCarousel,
      mostOrderedCarousel,
      fastestCarousel,
    ]) {
      expect(StyleSheet.flatten(horizontalScroller.props.style)).toMatchObject({
        direction: 'rtl',
      });
      expect(horizontalScroller.props.onContentSizeChange).toEqual(
        expect.any(Function),
      );
      expect(horizontalScroller.props.onMomentumScrollEnd).toEqual(
        expect.any(Function),
      );
    }
    for (const virtualizedCarousel of [mostOrderedCarousel, fastestCarousel]) {
      expect(virtualizedCarousel.props).toMatchObject({
        initialScrollIndex: 1,
        initialNumToRender: 8,
        maxToRenderPerBatch: 8,
        windowSize: 5,
        removeClippedSubviews: false,
      });
    }
    const offerStep = carousel.props.snapToInterval as number;
    expect(
      StyleSheet.flatten(screen.getByTestId('home-offer-dot-0').props.style)
        .backgroundColor,
    ).toBe('#08764F');
    fireEvent(carousel, 'momentumScrollEnd', {
      nativeEvent: { contentOffset: { x: offerStep * 6 } },
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('home-offer-dot-0').props.style)
        .backgroundColor,
    ).toBe('#DCE9E2');
    expect(
      StyleSheet.flatten(screen.getByTestId('home-offer-dot-3').props.style)
        .backgroundColor,
    ).toBe('#08764F');
  });
  it('maps physical hero positions and the initial centered slide consistently in both directions', () => {
    expect(getHeroIndex(6 * 100, 100, 5, false)).toBe(1);
    expect(getHeroIndex(6 * 100, 100, 5, true)).toBe(3);
    expect(getHeroInitialOffset(500, 100, 5, false)).toBe(500);
    expect(getHeroInitialOffset(500, 100, 5, true)).toBe(900);
    expect(getHeroIndex(900, 100, 5, true)).toBe(0);
  });
  it('recenters either loop edge onto the equivalent middle copy', () => {
    expect(getLoopedOffset(25, 500)).toBe(525);
    expect(getLoopedOffset(725, 500)).toBe(725);
    expect(getLoopedOffset(1125, 500)).toBe(625);
  });
  it('opens the menu with the selected category', () => {
    const screen = render(<HomeScreen />);
    fireEvent.press(screen.getByTestId('home-category-cat'));
    expect(router.push).toHaveBeenCalledWith({
      pathname: '/menu',
      params: { categoryId: 'cat' },
    });
  });
  it.each([
    ['Salads', 1],
    ['Sandwiches', 2],
    ['Drinks', 3],
    ['Juice', 3],
    ['Main dishes', 4],
    ['Grilled', 4],
    ['Desserts', 5],
    ['Pasta & Pizza', 0],
  ])('matches the %s category to its semantic icon', (nameEn, expectedIcon) => {
    expect(getCategoryIconIndex({ nameEn })).toBe(expectedIcon);
  });
});
