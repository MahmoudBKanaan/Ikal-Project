import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import {
  fireEvent,
  render,
  waitFor,
  within,
} from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import {
  getCategorySectionVerticalOffset,
  getCategoryIconSource,
  getHeroLeadingInset,
  getHeroVerticalOffset,
  getHeroWidth,
  getHomeCarouselPreview,
  HomeScreen,
} from './HomeScreen';
import {
  getCircularLogicalIndex,
  getWrappedRailPosition,
} from './CircularRail';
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
      categories: [
        { id: 'cat', nameEn: 'Meals' },
        { id: 'desserts', nameEn: 'Desserts', nameAr: 'حلويات' },
        { id: 'desserts-duplicate', nameEn: 'Sweets', nameAr: 'الحلى' },
      ],
      items: [
        {
          item: {
            id: 'item',
            menuCategoryId: 'cat',
            displayNameEn: 'Server Meal',
            displayNameAr: 'وجبة الخادم',
            descriptionEn: 'Fresh grilled chicken',
            descriptionAr: 'دَجَاج طازج',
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
jest.mock('@/features/commerce/use-public-offers', () => ({
  usePublicOffers: () => ({ data: { content: [] } }),
}));
jest.mock('./use-hero-images', () => ({
  useHeroImages: () => ({
    data: Array.from({ length: 5 }, (_, index) => ({
      id: `hero-${index}`,
      imageUrl: `http://localhost:8080/catalog/v1/luqma/heroes/0${(index % 3) + 1}.webp`,
      altText: `Hero ${index + 1}`,
      sortOrder: index,
      pixelWidth: 4970,
      pixelHeight: 2297,
    })),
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
      {
        cachePolicy: 'memory-disk',
        contentFit: 'cover',
        transition: 0,
      },
    );
    expect(
      StyleSheet.flatten(
        screen.getAllByTestId('catalog-title-measure-item')[0]!.props.style,
      ),
    ).toMatchObject({ fontSize: 16.38, lineHeight: 20.16 });
    expect(
      StyleSheet.flatten(screen.getByTestId('home-search-bar').props.style),
    ).toMatchObject({ flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(screen.getByTestId('home-search-icon').props.style),
    ).toMatchObject({ width: 36, height: 36 });
    expect(
      StyleSheet.flatten(screen.getByTestId('outlet-toggle').props.style),
    ).toMatchObject({
      minWidth: 139.2,
      maxWidth: 182.4,
      height: 38.4,
      borderRadius: 18,
      direction: 'ltr',
      flexDirection: 'row',
      justifyContent: 'space-between',
      gap: 6,
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('branch-selector-label').props.style,
      ),
    ).toMatchObject({
      fontSize: 13.6,
      lineHeight: 17,
      flex: 1,
      minWidth: 0,
      textAlign: 'left',
      writingDirection: 'ltr',
    });
    expect(screen.getByTestId('branch-selector-label').props).toMatchObject({
      adjustsFontSizeToFit: true,
      minimumFontScale: 0.8,
      numberOfLines: 1,
    });
    expect(screen.getByTestId('branch-selector-label').props.children).toBe(
      'Riyadh Flagship',
    );
    expect(
      StyleSheet.flatten(
        screen.getByTestId('branch-selector-icon-slot').props.style,
      ),
    ).toMatchObject({
      position: 'relative',
      marginTop: 0,
      flexShrink: 0,
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('branch-selector-icon-slot').props.style,
      ).right,
    ).toBeUndefined();
    expect(
      StyleSheet.flatten(screen.getAllByText('All')[0]!.props.style),
    ).toMatchObject({ fontSize: 12, lineHeight: 14.4 });
    expect(
      StyleSheet.flatten(screen.getAllByLabelText('increase')[0]!.props.style),
    ).toMatchObject({ width: 20, height: 20, borderRadius: 10 });
    expect(
      StyleSheet.flatten(screen.getAllByLabelText('decrease')[0]!.props.style),
    ).toMatchObject({ width: 20, height: 20, borderRadius: 10 });
    expect(
      StyleSheet.flatten(
        screen.getAllByTestId('catalog-controls-item')[0]!.props.style,
      ),
    ).toMatchObject({
      height: 30,
      marginHorizontal: 2,
      marginVertical: 4,
      flexDirection: 'row-reverse',
    });
    fireEvent.press(screen.getAllByLabelText('increase')[0]!);
    await waitFor(() =>
      expect(useCartStore.getState().lines[0]?.quantity).toBe(1),
    );
    expect(screen.getByTestId('home-cart-tray')).toBeTruthy();
    expect(screen.getByTestId('home-cart-row-catalog:item')).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('home-cart-row-catalog:item').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('home-cart-name-catalog:item').props.style,
      ),
    ).toMatchObject({
      marginLeft: 0,
      marginRight: 10,
      textAlign: 'left',
      writingDirection: 'ltr',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('home-cart-counter-catalog:item').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(screen.getByText('View cart')).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('home-view-cart').props.style),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(screen.getByTestId('home-view-cart-icon').props.style),
    ).toMatchObject({ transform: [{ scaleX: -1 }] });
    fireEvent.press(screen.getByLabelText('increase home cart quantity'));
    expect(useCartStore.getState().lines[0]?.quantity).toBe(2);
    fireEvent.changeText(screen.getByTestId('catalog-search'), 'missing');
    expect(screen.getByText('No matching items.')).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('home-search-layer').props.style),
    ).toMatchObject({ position: 'relative', zIndex: 20 });
    expect(
      StyleSheet.flatten(screen.getByTestId('home-search-results').props.style),
    ).toMatchObject({ position: 'absolute', top: 52, zIndex: 30 });
  });

  it('keeps compact Home titles static instead of running perpetual animations', () => {
    mockLocale = 'ar';
    const screen = render(<HomeScreen />);
    const title = screen.getAllByTestId('catalog-title-item')[0]!;
    fireEvent(title, 'layout', { nativeEvent: { layout: { width: 50 } } });
    fireEvent(
      screen.getAllByTestId('catalog-title-measure-item')[0]!,
      'textLayout',
      {
        nativeEvent: { lines: [{ width: 300 }] },
      },
    );
    expect(screen.queryByTestId('catalog-title-track-item')).toBeNull();
    expect(
      screen.getAllByTestId('catalog-title-static-item').length,
    ).toBeGreaterThan(0);
    expect(title.props.accessibilityHint).toBeUndefined();
    expect(
      StyleSheet.flatten(
        screen.getAllByTestId('catalog-title-measure-item')[0]!.props.style,
      ),
    ).toMatchObject({ position: 'absolute', opacity: 0 });
    expect(
      screen.getAllByTestId('catalog-title-measure-item')[0]!.props
        .pointerEvents,
    ).toBe('none');
  });

  it('loads both lower carousels immediately without animating their English titles', () => {
    const screen = render(<HomeScreen />);
    expect(screen.getByTestId('home-fastest-carousel')).toBeTruthy();

    for (const carouselId of [
      'home-most-ordered-carousel',
      'home-fastest-carousel',
    ]) {
      const carousel = within(screen.getByTestId(carouselId));
      const title = carousel.getAllByTestId('catalog-title-item')[0]!;
      const measure = carousel.getAllByTestId('catalog-title-measure-item')[0]!;

      fireEvent(title, 'layout', {
        nativeEvent: { layout: { width: 50 } },
      });
      fireEvent(measure, 'textLayout', {
        nativeEvent: { lines: [{ width: 300 }] },
      });

      expect(carousel.queryByTestId('catalog-title-track-item')).toBeNull();
      expect(
        carousel.getAllByTestId('catalog-title-static-item').length,
      ).toBeGreaterThan(0);
      expect(title.props.accessibilityHint).toBeUndefined();
    }
  });
  it('shows English-only overlay results and opens an item without routing to the menu first', () => {
    const screen = render(<HomeScreen />);
    const input = screen.getByTestId('catalog-search');
    expect(input.props).toMatchObject({
      accessibilityLabel: 'Search the menu',
      returnKeyType: 'search',
      enterKeyHint: 'search',
      autoCapitalize: 'none',
      autoCorrect: false,
      spellCheck: false,
    });

    fireEvent.changeText(input, 'دجاج');
    expect(screen.queryByTestId('home-search-result-item')).toBeNull();
    expect(screen.getByText('No matching items.')).toBeTruthy();
    fireEvent.press(screen.getByLabelText('Clear search'));
    expect(screen.getByTestId('catalog-search').props.value).toBe('');

    fireEvent.changeText(screen.getByTestId('catalog-search'), 'grilled');
    fireEvent(screen.getByTestId('catalog-search'), 'submitEditing');
    expect(router.push).not.toHaveBeenCalled();
    fireEvent.press(screen.getByTestId('home-search-result-item'));
    expect(router.push).toHaveBeenCalledWith({
      pathname: '/menu/items/[id]',
      params: { id: 'item', returnTo: 'menu' },
    });
  });
  it('shows Arabic-only overlay results when Arabic is active', () => {
    mockLocale = 'ar';
    const screen = render(<HomeScreen />);
    fireEvent.changeText(screen.getByTestId('catalog-search'), 'grilled');
    expect(screen.queryByTestId('home-search-result-item')).toBeNull();
    expect(screen.getByText('لا توجد نتائج مطابقة.')).toBeTruthy();
    fireEvent.changeText(screen.getByTestId('catalog-search'), 'دجاج');
    const result = screen.getByTestId('home-search-result-item');
    expect(result).toBeTruthy();
    expect(within(result).getByText('وجبة الخادم')).toBeTruthy();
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

    expect(
      StyleSheet.flatten(screen.getByTestId('home-search-bar').props.style),
    ).toMatchObject({ flexDirection: 'row' });
    expect(
      StyleSheet.flatten(screen.getByTestId('home-search-icon').props.style),
    ).toMatchObject({ width: 40, height: 40 });
    expect(
      StyleSheet.flatten(screen.getByTestId('outlet-toggle').props.style),
    ).toMatchObject({ height: 48, minWidth: 145, maxWidth: 190 });
    expect(
      StyleSheet.flatten(
        screen.getAllByTestId('catalog-title-measure-item')[0]!.props.style,
      ),
    ).toMatchObject({ fontSize: 23.4, lineHeight: 28.8 });

    expect(StyleSheet.flatten(carousel.props.style)).toMatchObject({
      direction: 'ltr',
      width: expect.any(Number),
      alignSelf: 'center',
      overflow: 'visible',
      marginTop: expect.any(Number),
    });
    expect(StyleSheet.flatten(indicators.props.style)).toMatchObject({
      flexDirection: 'row-reverse',
      height: 26,
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('home-category-section').props.style,
      ),
    ).toMatchObject({ minHeight: 32 });
    expect(carousel.props).toMatchObject({
      bounces: false,
      overScrollMode: 'never',
      disableIntervalMomentum: false,
      pagingEnabled: true,
      scrollEventThrottle: 16,
    });
    expect(carousel.props.snapToInterval).toBeUndefined();
    expect(StyleSheet.flatten(firstOffer.props.style)).toMatchObject({
      overflow: 'visible',
      elevation: 4,
      shadowOpacity: 0.16,
    });
    expect(
      StyleSheet.flatten(firstOffer.props.style).transform,
    ).toBeUndefined();
    expect(StyleSheet.flatten(firstOffer.props.style).aspectRatio).toBeCloseTo(
      2048 / 946,
    );
    expect(screen.getByTestId('home-offer-image-0').props).toMatchObject({
      contentFit: 'cover',
      cachePolicy: 'memory-disk',
      allowDownscaling: true,
      decodeFormat: 'rgb',
      recyclingKey: 'hero-0',
    });
    expect(carousel.props.contentOffset.x).toBeGreaterThan(0);
    expect(screen.getAllByTestId('home-offer-image-0')).toHaveLength(1);
    for (const horizontalScroller of [
      categoryCarousel,
      mostOrderedCarousel,
      fastestCarousel,
    ]) {
      expect(StyleSheet.flatten(horizontalScroller.props.style)).toMatchObject({
        direction: 'ltr',
        width: expect.any(Number),
        alignSelf: 'center',
      });
      expect(horizontalScroller.props).toMatchObject({
        bounces: false,
        overScrollMode: 'never',
        scrollEventThrottle: 16,
      });
      expect(horizontalScroller.props.contentOffset.x).toBeGreaterThan(0);
      expect(horizontalScroller.props.onMomentumScrollEnd).toBeUndefined();
    }
    for (const itemCarousel of [mostOrderedCarousel, fastestCarousel]) {
      expect(StyleSheet.flatten(itemCarousel.props.style)).toMatchObject({
        height: 197,
      });
    }
    expect(carousel.props.onMomentumScrollEnd).toBeUndefined();
    expect(
      StyleSheet.flatten(screen.getByTestId('home-offer-dot-0').props.style)
        .backgroundColor,
    ).toBe('#08764F');
  });
  it('enlarges only the Arabic hero and keeps the hero two percent below its original position', () => {
    const arabicWidth = getHeroWidth(390, true);
    expect(arabicWidth).toBeCloseTo(360.36);
    expect(getHeroWidth(390, false)).toBeCloseTo(327.6);
    expect(getHeroVerticalOffset(844)).toBeCloseTo(16.88);
    expect(getHeroLeadingInset(390, arabicWidth, 12) + 6).toBeCloseTo(
      (390 - arabicWidth) / 2,
    );
  });
  it('moves the category section and all following sections upward by two viewport-height percent', () => {
    expect(getCategorySectionVerticalOffset(844)).toBeCloseTo(-16.88);
  });
  it('keeps each automatically loaded home carousel to a bounded preview', () => {
    expect(
      getHomeCarouselPreview(Array.from({ length: 12 }, (_, index) => index)),
    ).toEqual(Array.from({ length: 8 }, (_, index) => index));
  });
  it('maps the unchanged virtual scroll offset in both directions', () => {
    expect(getCircularLogicalIndex(100, 100, 5, false)).toBe(1);
    expect(getCircularLogicalIndex(100, 100, 5, true)).toBe(4);
    expect(getCircularLogicalIndex(600, 100, 5, false)).toBe(1);
    expect(getCircularLogicalIndex(-100, 100, 5, false)).toBe(4);
  });
  it('wraps one mounted item per logical slot without stop-time recentering', () => {
    expect(getWrappedRailPosition(0, 0, 100, 300, 18)).toBe(18);
    expect(getWrappedRailPosition(1, 0, 100, 300, 18)).toBe(118);
    expect(getWrappedRailPosition(0, 50, 100, 300, 18)).toBe(-32);
    expect(getWrappedRailPosition(1, 100, 100, 300, 18)).toBe(18);
  });
  it('places the next hero in the exact previous hero position after one page', () => {
    const pageWidth = 390;
    const leadingInset = getHeroLeadingInset(
      pageWidth,
      getHeroWidth(pageWidth, true),
      12,
    );

    expect(
      getWrappedRailPosition(
        1,
        pageWidth,
        pageWidth,
        pageWidth * 3,
        leadingInset,
      ),
    ).toBeCloseTo(leadingInset);
  });
  it('opens the menu with the selected category', () => {
    const screen = render(<HomeScreen />);
    fireEvent.press(screen.getByTestId('home-category-cat'));
    expect(router.push).toHaveBeenCalledWith({
      pathname: '/menu',
      params: { categoryId: 'cat' },
    });
  });
  it('shows independently managed categories with their live Arabic names', () => {
    mockLocale = 'ar';
    const screen = render(<HomeScreen />);
    expect(screen.getByTestId('home-category-desserts')).toBeTruthy();
    expect(screen.getByTestId('home-category-desserts-duplicate')).toBeTruthy();
    expect(screen.getAllByText('حلويات').length).toBeGreaterThan(0);
    expect(screen.getAllByText('الحلى').length).toBeGreaterThan(0);
  });
  it('uses the uploaded category icon instead of inferring a predefined icon', () => {
    const source = getCategoryIconSource({
      nameEn: 'Any category name',
      iconUrl: '/api/v1/public/menu-categories/category-id/icon?v=file-id',
    });
    expect(source).toMatchObject({
      uri: expect.stringMatching(
        /\/api\/v1\/public\/menu-categories\/category-id\/icon\?v=file-id$/,
      ),
    });
  });
});
