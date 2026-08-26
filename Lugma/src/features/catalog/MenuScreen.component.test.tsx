import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import {
  act,
  fireEvent,
  render,
  waitFor,
  within,
} from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import {
  CatalogCard,
  getTitleAvailableWidth,
  getTitleMarqueeDuration,
  getTitleMarqueeRange,
} from './CatalogCard';
import {
  getCategoryLoopOffset,
  getMenuContentCartPadding,
  classifyFoodPreference,
  FOOD_PREFERENCE_CLASSIFICATION,
  MENU_CARD_SHADOW_CLEARANCE,
  MENU_CATEGORY_LOOP_COPIES,
  MENU_LIST_VIRTUALIZATION,
  MenuScreen,
} from './MenuScreen';
import type { CatalogItem } from './catalog-api';
import { useCatalogContext } from './store';
import { useCartStore } from '@/features/cart/store';

let mockCategoryId: string | undefined;
let mockQuery: string | undefined;
let mockLocale: 'ar' | 'en' = 'en';
let mockOffers: Record<string, unknown>[] = [];
const mockLoadRatings =
  jest.fn<
    (menuItemId: string) => Promise<{ average: number; total: number }>
  >();
jest.mock('expo-router', () => ({
  router: { push: jest.fn(), replace: jest.fn() },
  useLocalSearchParams: () => ({
    categoryId: mockCategoryId,
    query: mockQuery,
  }),
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('@/features/commerce/use-public-offers', () => ({
  usePublicOffers: () => ({ data: { content: mockOffers } }),
}));
jest.mock('@/features/commerce/commerce-api', () => ({
  loadRatings: (menuItemId: string) => mockLoadRatings(menuItemId),
}));
jest.mock('./use-catalog', () => ({
  useCatalog: () => ({
    data: {
      outletIds: ['outlet'],
      categories: [
        { id: 'cat', nameEn: 'Meals' },
        { id: 'other', nameEn: 'Desserts' },
      ],
      items: [
        {
          item: {
            id: 'item',
            menuCategoryId: 'cat',
            displayNameEn: 'Server Meal',
            displayNameAr: 'كلوب ساندوتش',
            estimatedPrepMinutes: 12,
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
        {
          item: {
            id: 'other-item',
            menuCategoryId: 'other',
            displayNameEn: 'Other Meal',
            displayNameAr: 'مقبلات متنوعة',
            estimatedPrepMinutes: 8,
          },
          detail: {
            prices: [
              {
                outletId: 'outlet',
                price: '18',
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
jest.mock('./use-outlets', () => ({
  useOutlets: () => ({
    data: [
      {
        id: 'outlet',
        nameAr: 'لقمة فرع الرياض',
        nameEn: 'Luqma Riyadh Flagship',
        city: 'Riyadh',
      },
    ],
  }),
}));

describe('MenuScreen', () => {
  beforeEach(() => {
    mockCategoryId = undefined;
    mockQuery = undefined;
    mockLocale = 'en';
    mockOffers = [];
    mockLoadRatings.mockReset();
    mockLoadRatings.mockResolvedValue({ average: 0, total: 0 });
    useCatalogContext.setState({ outletId: 'outlet', favorites: [] });
    useCartStore.setState({
      outletId: 'outlet',
      channel: 'MOBILE_PICKUP',
      lines: [],
    });
  });
  it('adds a newly managed item with a global price to the selected outlet cart', () => {
    const entry = {
      item: {
        id: 'new-item',
        displayNameEn: 'New managed item',
        displayNameAr: 'صنف جديد',
      },
      detail: {
        prices: [{ price: '5', currency: 'SAR', status: 'ACTIVE' }],
        availability: [{ outletId: 'outlet', available: true }],
      },
    } as CatalogItem;
    const screen = render(<CatalogCard entry={entry} index={0} />);

    fireEvent.press(screen.getByLabelText('increase'));

    expect(useCartStore.getState()).toMatchObject({
      outletId: 'outlet',
      lines: [
        {
          key: 'catalog:new-item',
          menuItemId: 'new-item',
          quantity: 1,
        },
      ],
    });
  });
  it('filters real menu results and exposes sort/filter controls', () => {
    const screen = render(<MenuScreen />);
    expect(screen.getByTestId('menu-search-bar')).toHaveStyle({
      minHeight: 50.6,
    });
    expect(screen.getAllByText('Server Meal').length).toBeGreaterThan(0);
    expect(
      screen
        .getAllByText('Server Meal')
        .some((node) => StyleSheet.flatten(node.props.style).fontSize === 20),
    ).toBe(true);
    expect(
      StyleSheet.flatten(
        screen.getByTestId('catalog-title-measure-item').props.style,
      ),
    ).toMatchObject({ fontSize: 20, lineHeight: 25.6 });
    fireEvent(screen.getByTestId('catalog-title-item'), 'layout', {
      nativeEvent: { layout: { width: 120 } },
    });
    fireEvent(screen.getByTestId('catalog-title-measure-item'), 'textLayout', {
      nativeEvent: { lines: [{ width: 260 }] },
    });
    expect(screen.getByTestId('catalog-title-track-item')).toBeTruthy();
    expect(screen.queryByText('⌄')).toBeNull();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('menu-filter-chevron-slot').props.style,
      ),
    ).toMatchObject({
      width: 22,
      height: 22,
      alignItems: 'center',
      justifyContent: 'center',
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('menu-filter-chevron').props.style),
    ).toMatchObject({
      width: 10,
      height: 10,
      borderRightWidth: 2.5,
      borderBottomWidth: 2.5,
      transform: [{ rotate: '45deg' }],
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('menu-sort-chevron').props.style),
    ).toMatchObject({ transform: [{ rotate: '45deg' }] });
    fireEvent.press(screen.getByTestId('menu-filter'));
    expect(screen.getByTestId('filter-panel')).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('menu-filter-panel-header').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(screen.getByTestId('menu-catalog-list')).toBeTruthy();
    expect(screen.getByTestId('catalog-card-item')).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('catalog-controls-item').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    for (const label of ['increase', 'decrease']) {
      expect(
        StyleSheet.flatten(screen.getAllByLabelText(label)[0]!.props.style),
      ).toMatchObject({ transform: [{ scale: 0.9 }] });
    }
    expect(
      screen.getByTestId('menu-catalog-list').props.removeClippedSubviews,
    ).toBe(false);
    expect(
      screen.getByTestId('menu-catalog-list').props.stickyHeaderIndices,
    ).toEqual([]);
    expect(screen.getByText('Vegan')).toBeTruthy();
    expect(screen.getByText('Drinks')).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('menu-filter-chevron').props.style),
    ).toMatchObject({ transform: [{ rotate: '225deg' }] });
    fireEvent(screen.getByTestId('menu-catalog-list'), 'scrollBeginDrag', {
      nativeEvent: {},
    });
    fireEvent(screen.getByTestId('menu-catalog-list'), 'scrollEndDrag', {
      nativeEvent: {},
    });
    expect(screen.getByTestId('filter-panel')).toBeTruthy();
    expect(screen.getByTestId('menu-filter').props.accessibilityState).toEqual({
      expanded: true,
    });
    fireEvent.press(screen.getByTestId('menu-filter'));
    expect(screen.queryByTestId('filter-panel')).toBeNull();
    expect(
      screen.getByTestId('menu-catalog-list').props.removeClippedSubviews,
    ).toBe(true);
    fireEvent.press(screen.getByTestId('menu-filter'));
    fireEvent.press(screen.getByTestId('menu-sort'));
    expect(screen.getByTestId('sort-panel')).toBeTruthy();
    expect(screen.getByTestId('menu-sort-option-default')).toBeTruthy();
    expect(screen.getByTestId('menu-sort-option-rating-high')).toBeTruthy();
    expect(screen.getByTestId('menu-sort-option-price-low')).toBeTruthy();
    expect(screen.getByTestId('menu-sort-option-price-high')).toBeTruthy();
    expect(screen.getByTestId('menu-sort-option-prep-fast')).toBeTruthy();
    fireEvent.changeText(screen.getByTestId('menu-search'), 'missing');
    expect(screen.getByText('No matching items.')).toBeTruthy();
  });
  it('resets search, category, price, and food-preference filters together', () => {
    const screen = render(<MenuScreen />);
    fireEvent.press(screen.getByTestId('menu-filter'));
    const panel = within(screen.getByTestId('filter-panel'));

    expect(
      screen.getByTestId('menu-reset-filters').props.accessibilityState,
    ).toEqual({
      disabled: true,
    });
    const filterHeader = screen.getByTestId('menu-filter-panel-header');
    expect(StyleSheet.flatten(filterHeader.props.style)).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(filterHeader.props.children[0].props.testID).toBe(
      'menu-reset-filters',
    );
    fireEvent.changeText(screen.getByTestId('menu-search'), 'missing');
    fireEvent.press(panel.getByText('Under 20 SAR'));
    fireEvent.press(panel.getByText('Desserts'));
    fireEvent.press(panel.getByText('Vegan'));
    expect(screen.getByText('No matching items.')).toBeTruthy();
    expect(
      screen.getByTestId('menu-reset-filters').props.accessibilityState,
    ).toEqual({
      disabled: false,
    });

    fireEvent.press(screen.getByTestId('menu-reset-filters'));

    expect(screen.getByTestId('menu-search').props.value).toBe('');
    expect(screen.getAllByText('Server Meal').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Other Meal').length).toBeGreaterThan(0);
    expect(
      panel.getByLabelText('Under 20 SAR').props.accessibilityState,
    ).toEqual({
      selected: false,
    });
    expect(panel.getByLabelText('Desserts').props.accessibilityState).toEqual({
      selected: false,
    });
    expect(panel.getByLabelText('Vegan').props.accessibilityState).toEqual({
      selected: false,
    });
  });
  it('reflects a real item offer in the menu card and cart selection', () => {
    mockOffers = [
      {
        id: 'offer',
        code: 'SERVER_MEAL_21',
        menuItemId: 'item',
        titleEn: 'Server Meal special',
        discountType: 'FIXED_ITEM_PRICE',
        discountValue: 21,
        startsAt: '2026-01-01T00:00:00Z',
      },
    ];
    const screen = render(<MenuScreen />);

    expect(screen.getByTestId('catalog-offer-badge-item')).toBeTruthy();
    expect(
      screen.getByTestId('catalog-regular-price-item').props.children,
    ).toBe('26');
    expect(
      within(screen.getByTestId('catalog-price-item')).getByText('21'),
    ).toBeTruthy();
    fireEvent.press(
      within(screen.getByTestId('catalog-card-item')).getByLabelText(
        'increase',
      ),
    );
    expect(useCartStore.getState().couponCode).toBe('SERVER_MEAL_21');
  });
  it('anchors the Arabic offer badge to the physical left edge', () => {
    mockLocale = 'ar';
    mockOffers = [
      {
        id: 'offer',
        code: 'SERVER_MEAL_21',
        menuItemId: 'item',
        titleAr: 'عرض الوجبة',
        discountType: 'FIXED_ITEM_PRICE',
        discountValue: 21,
        startsAt: '2026-01-01T00:00:00Z',
      },
    ];
    const screen = render(<MenuScreen />);
    expect(screen.getByTestId('menu-search-bar')).toHaveStyle({
      minHeight: 46,
    });
    const badge = StyleSheet.flatten(
      screen.getByTestId('catalog-offer-badge-item').props.style,
    );

    expect(badge).toMatchObject({ position: 'absolute', end: 8 });
    expect(badge.left).toBeUndefined();
    expect(
      within(screen.getByTestId('catalog-offer-badge-item')).getByText('عرض'),
    ).toBeTruthy();
  });
  it('uses the canonical food-preference classification without a vegan fallback', () => {
    const item = (
      displayNameEn: string,
      descriptionEn = '',
      displayNameAr = '',
    ) =>
      ({
        item: { displayNameEn, descriptionEn, displayNameAr },
        detail: {},
      }) as CatalogItem;

    expect(classifyFoodPreference(item('Beef Kebab'))).toBe('meat');
    expect(classifyFoodPreference(item('Lamb stew'))).toBe('meat');
    expect(classifyFoodPreference(item('Grilled chicken'))).toBe('chicken');
    expect(classifyFoodPreference(item('Chicken meat wrap'))).toBe('chicken');

    for (const [preference, names] of Object.entries(
      FOOD_PREFERENCE_CLASSIFICATION,
    )) {
      for (const name of names) {
        expect(classifyFoodPreference(item(name))).toBe(preference);
      }
    }
    expect(classifyFoodPreference(item('Creamy Pasta'))).toBeNull();
    expect(classifyFoodPreference(item('Mystery special'))).toBeNull();
    expect(classifyFoodPreference(item('Cappuccino'))).toBe('drinks');
    expect(classifyFoodPreference(item('Caesar Salad'))).toBe('vegan');
  });
  it('shows the four requested Arabic food-preference labels', () => {
    mockLocale = 'ar';
    const screen = render(<MenuScreen />);

    fireEvent.press(screen.getByTestId('menu-filter'));
    expect(
      StyleSheet.flatten(
        screen.getByTestId('menu-filter-panel-header').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row' });
    for (const label of ['لحوم', 'دجاج', 'نباتي', 'مشروبات']) {
      expect(screen.getByText(label)).toBeTruthy();
    }
  });
  it('enlarges the category bar and renders three stable loop copies', () => {
    const screen = render(<MenuScreen />);
    const carousel = screen.getByTestId('menu-category-carousel');
    const category = StyleSheet.flatten(
      screen.getByTestId('menu-category-all').props.style,
    );

    expect(category).toMatchObject({
      minHeight: 42,
      paddingHorizontal: 13,
      borderRadius: 21,
      gap: 5,
    });
    expect(category.width).toBeUndefined();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('menu-category-other-label').props.style,
      ),
    ).toMatchObject({
      flexShrink: 0,
      fontSize: 13.65,
      lineHeight: 16.38,
    });
    expect(
      screen.getByTestId('menu-category-other-label').props.numberOfLines,
    ).toBe(1);
    expect(carousel.props).toMatchObject({
      horizontal: true,
      bounces: false,
      overScrollMode: 'never',
      onMomentumScrollEnd: expect.any(Function),
    });
    for (let index = 0; index < MENU_CATEGORY_LOOP_COPIES; index += 1) {
      const loopSet = within(
        screen.getByTestId(`menu-category-loop-set-${index}`),
      );
      expect(loopSet.getByText('All')).toBeTruthy();
      expect(loopSet.getByText('Meals')).toBeTruthy();
      expect(loopSet.getByText('Desserts')).toBeTruthy();
    }
    expect(screen.getAllByText('All')).toHaveLength(3);
    expect(screen.getAllByText('Meals')).toHaveLength(3);
  });

  it('does not reorder category slots when scrolling ends inside the middle copy', () => {
    const screen = render(<MenuScreen />);
    const carousel = screen.getByTestId('menu-category-carousel');
    const labelsBefore = screen
      .getAllByText(/^(All|Meals|Desserts)$/)
      .map((node) => node.props.children);

    fireEvent(carousel, 'momentumScrollEnd', {
      nativeEvent: { contentOffset: { x: 725 } },
    });

    expect(
      screen
        .getAllByText(/^(All|Meals|Desserts)$/)
        .map((node) => node.props.children),
    ).toEqual(labelsBefore);
  });

  it('recenters either category loop edge onto the equivalent middle copy', () => {
    expect(getCategoryLoopOffset(25, 500)).toBe(525);
    expect(getCategoryLoopOffset(725, 500)).toBe(725);
    expect(getCategoryLoopOffset(1125, 500)).toBe(625);
  });
  it('starts filtered when opened from a home category', () => {
    mockCategoryId = 'cat';
    const screen = render(<MenuScreen />);
    expect(screen.getAllByText('Server Meal').length).toBeGreaterThan(0);
    expect(screen.getByTestId('menu-catalog-list').props).toMatchObject({
      initialNumToRender: 4,
      maxToRenderPerBatch: 4,
      updateCellsBatchingPeriod: 64,
      windowSize: 3,
      removeClippedSubviews: true,
    });
    expect(MENU_LIST_VIRTUALIZATION).toEqual({
      initialNumToRender: 4,
      maxToRenderPerBatch: 4,
      updateCellsBatchingPeriod: 64,
      windowSize: 3,
    });
    expect(MENU_CARD_SHADOW_CLEARANCE).toEqual({
      horizontal: 24,
      vertical: 17,
    });
    expect(screen.queryByText('Other Meal')).toBeNull();
  });
  it('preserves a search submitted from the homepage', () => {
    mockQuery = 'Server';
    const screen = render(<MenuScreen />);
    expect(screen.getByTestId('menu-search').props.value).toBe('Server');
    expect(screen.getAllByText('Server Meal').length).toBeGreaterThan(0);
    expect(screen.queryByText('Other Meal')).toBeNull();
  });
  it('uses the homepage top bar in English', () => {
    const screen = render(<MenuScreen />);

    expect(
      StyleSheet.flatten(screen.getByTestId('commerce-header').props.style),
    ).toMatchObject({ height: 108, flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(screen.getByTestId('outlet-toggle').props.style),
    ).toMatchObject({
      minWidth: 139.2,
      maxWidth: 182.4,
      height: 38.4,
      direction: 'ltr',
      flexDirection: 'row',
    });
    expect(screen.getByTestId('branch-selector-label').props).toMatchObject({
      adjustsFontSizeToFit: true,
      minimumFontScale: 0.8,
      numberOfLines: 1,
    });
  });
  it('matches the Arabic design card proportions and physical control order', () => {
    mockLocale = 'ar';
    const screen = render(<MenuScreen />);
    const card = StyleSheet.flatten(
      screen.getByTestId('catalog-card-item').props.style,
    );
    const image = StyleSheet.flatten(
      screen.getByTestId('catalog-image-item').props.style,
    );
    const favorite = StyleSheet.flatten(
      screen.getByTestId('favorite-toggle-item').props.style,
    );
    const meta = StyleSheet.flatten(
      screen.getByTestId('catalog-meta-item').props.style,
    );
    const controls = StyleSheet.flatten(
      screen.getByTestId('catalog-controls-item').props.style,
    );
    const header = StyleSheet.flatten(
      screen.getByTestId('commerce-header').props.style,
    );

    expect(header).toMatchObject({ height: 88 });
    expect(card).toMatchObject({ width: '46.5%', minHeight: 250 });
    expect(image).toMatchObject({ width: '100%', height: 140 });
    expect(favorite).toMatchObject({ start: 8, width: 30, height: 30 });
    expect(meta).toMatchObject({ direction: 'ltr', minHeight: 34 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('catalog-title-measure-item').props.style,
      ),
    ).toMatchObject({ fontSize: 25, lineHeight: 32 });
    expect(controls).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row',
      height: 41.14,
    });
    expect(
      StyleSheet.flatten(screen.getAllByLabelText('increase')[0]!.props.style),
    ).toMatchObject({
      width: 39.204,
      height: 39.204,
      borderRadius: 19.602,
    });
    expect(
      StyleSheet.flatten(screen.getAllByLabelText('decrease')[0]!.props.style),
    ).toMatchObject({
      width: 39.204,
      height: 39.204,
      borderRadius: 19.602,
    });
    expect(
      StyleSheet.flatten(screen.getAllByLabelText('increase')[0]!.props.style)
        .transform,
    ).toBeUndefined();
    expect(
      StyleSheet.flatten(screen.getAllByLabelText('decrease')[0]!.props.style)
        .transform,
    ).toBeUndefined();
    expect(
      screen.getByTestId('catalog-price-item').props.children[0].props.source,
    ).toBeTruthy();
  });
  it('keeps fully visible item titles static', () => {
    const screen = render(<MenuScreen />);
    fireEvent(screen.getByTestId('catalog-title-item'), 'layout', {
      nativeEvent: { layout: { width: 260 } },
    });
    fireEvent(screen.getByTestId('catalog-title-measure-item'), 'textLayout', {
      nativeEvent: { lines: [{ width: 120 }] },
    });
    expect(screen.queryByTestId('catalog-title-track-item')).toBeNull();
    expect(
      screen.getByTestId('catalog-title-item').props.accessibilityHint,
    ).toBeUndefined();
  });
  it('loops overflowing Arabic titles continuously from right to left', () => {
    mockLocale = 'ar';
    const screen = render(<MenuScreen />);
    fireEvent(screen.getByTestId('catalog-title-item'), 'layout', {
      nativeEvent: { layout: { width: 120 } },
    });
    fireEvent(screen.getByTestId('catalog-title-measure-item'), 'textLayout', {
      nativeEvent: { lines: [{ width: 260 }] },
    });
    expect(screen.getByTestId('catalog-title-track-item')).toBeTruthy();
    expect(
      screen.getByTestId('catalog-title-item').props.accessibilityHint,
    ).toBe('Scrolls continuously from right to left');
    expect(getTitleMarqueeRange(250, true)).toEqual({ start: 0, end: -250 });
  });
  it('animates only the focused visible overflowing title and pauses while scrolling', () => {
    mockLocale = 'ar';
    const screen = render(<MenuScreen />);
    for (const id of ['item', 'other-item']) {
      fireEvent(screen.getByTestId(`catalog-title-${id}`), 'layout', {
        nativeEvent: { layout: { width: 170 } },
      });
      fireEvent(
        screen.getByTestId(`catalog-title-measure-${id}`),
        'textLayout',
        {
          nativeEvent: { lines: [{ width: 165 }] },
        },
      );
    }

    expect(getTitleAvailableWidth(170, true, false)).toBe(160);
    expect(screen.getByTestId('catalog-title-track-item')).toBeTruthy();
    expect(screen.queryByTestId('catalog-title-track-other-item')).toBeNull();

    fireEvent(screen.getByTestId('menu-catalog-list'), 'scrollBeginDrag');
    expect(screen.queryByTestId('catalog-title-track-item')).toBeNull();
    fireEvent(screen.getByTestId('menu-catalog-list'), 'momentumScrollEnd');
    expect(screen.getByTestId('catalog-title-track-item')).toBeTruthy();
  });
  it('uses the language direction and a moderate constant marquee speed', () => {
    expect(getTitleMarqueeRange(250, false)).toEqual({ start: -250, end: 0 });
    expect(getTitleMarqueeDuration(380)).toBe(10_000);
  });

  it('shows neutral hearts until selected and moves favorites to the front', () => {
    const screen = render(<MenuScreen />);
    const list = screen.getByTestId('menu-catalog-list');

    const inactiveFill = screen.getByTestId('favorite-heart-other-item-path', {
      includeHiddenElements: true,
    }).props.fill;
    expect(
      screen.getByTestId('favorite-toggle-other-item').props.accessibilityState,
    ).toEqual({ checked: false });
    expect(
      list.props.data.map((entry: { item: { id: string } }) => entry.item.id),
    ).toEqual(['item', 'other-item']);

    fireEvent.press(screen.getByTestId('favorite-toggle-other-item'));

    expect(
      screen.getByTestId('favorite-heart-other-item-path', {
        includeHiddenElements: true,
      }).props.fill,
    ).not.toEqual(inactiveFill);
    expect(
      screen.getByTestId('favorite-toggle-other-item').props.accessibilityState,
    ).toEqual({ checked: true });
    expect(
      screen
        .getByTestId('menu-catalog-list')
        .props.data.map((entry: { item: { id: string } }) => entry.item.id),
    ).toEqual(['other-item', 'item']);
  });

  it('sorts by the selected price, prep, and published catalog rules', () => {
    const screen = render(<MenuScreen />);
    const listIds = () =>
      screen
        .getByTestId('menu-catalog-list')
        .props.data.map((entry: { item: { id: string } }) => entry.item.id);

    expect(listIds()).toEqual(['item', 'other-item']);
    fireEvent.press(screen.getByTestId('menu-sort'));
    fireEvent.press(screen.getByTestId('menu-sort-option-price-low'));
    expect(listIds()).toEqual(['other-item', 'item']);
    expect(
      screen.getByTestId('menu-sort-option-price-low').props.accessibilityState,
    ).toEqual({ selected: true });
    fireEvent.press(screen.getByTestId('menu-sort-option-price-high'));
    expect(listIds()).toEqual(['item', 'other-item']);
    fireEvent.press(screen.getByTestId('menu-sort-option-prep-fast'));
    expect(listIds()).toEqual(['other-item', 'item']);
    fireEvent.press(screen.getByTestId('menu-sort-option-default'));
    expect(listIds()).toEqual(['item', 'other-item']);
  });

  it('uses a smaller English sort-list type than the Arabic labels', () => {
    const english = render(<MenuScreen />);
    fireEvent.press(english.getByTestId('menu-sort'));
    expect(
      StyleSheet.flatten(
        within(english.getByTestId('menu-sort-option-prep-fast')).getByText(
          'Fastest preparation',
        ).props.style,
      ),
    ).toMatchObject({ fontSize: 11.2 });
    english.unmount();

    mockLocale = 'ar';
    const arabic = render(<MenuScreen />);
    fireEvent.press(arabic.getByTestId('menu-sort'));
    expect(
      StyleSheet.flatten(
        within(arabic.getByTestId('menu-sort-option-prep-fast')).getByText(
          'الأسرع تحضيراً',
        ).props.style,
      ),
    ).toMatchObject({ fontSize: 14 });
  });

  it('sorts by the public ratings feed when highest rated is selected', async () => {
    mockLoadRatings.mockImplementation(async (menuItemId) =>
      menuItemId === 'item'
        ? { average: 3.2, total: 8 }
        : { average: 4.9, total: 5 },
    );
    const screen = render(<MenuScreen />);
    fireEvent.press(screen.getByTestId('menu-sort'));
    await act(async () => {
      fireEvent.press(screen.getByTestId('menu-sort-option-rating-high'));
    });

    await waitFor(() => {
      expect(
        screen
          .getByTestId('menu-catalog-list')
          .props.data.map((entry: { item: { id: string } }) => entry.item.id),
      ).toEqual(['other-item', 'item']);
    });
    expect(mockLoadRatings).toHaveBeenCalledWith('item');
    expect(mockLoadRatings).toHaveBeenCalledWith('other-item');
    expect(screen.queryByTestId('menu-sort-ratings-loading')).toBeNull();
  });

  it('shows a loading state until public ratings arrive', async () => {
    let resolveItem!: (value: { average: number; total: number }) => void;
    mockLoadRatings.mockImplementation(
      (menuItemId) =>
        new Promise((resolve) => {
          if (menuItemId === 'item') resolveItem = resolve;
          else resolve({ average: 4.9, total: 5 });
        }),
    );
    const screen = render(<MenuScreen />);
    fireEvent.press(screen.getByTestId('menu-sort'));
    fireEvent.press(screen.getByTestId('menu-sort-option-rating-high'));

    expect(await screen.findByTestId('menu-sort-ratings-loading')).toBeTruthy();
    await act(async () => {
      resolveItem({ average: 3.2, total: 8 });
    });
    await waitFor(() => {
      expect(screen.queryByTestId('menu-sort-ratings-loading')).toBeNull();
    });
  });

  it('keeps an explicit sort when a later item is favorited', () => {
    const screen = render(<MenuScreen />);
    fireEvent.press(screen.getByTestId('menu-sort'));
    fireEvent.press(screen.getByTestId('menu-sort-option-price-high'));
    fireEvent.press(screen.getByTestId('favorite-toggle-other-item'));

    expect(
      screen
        .getByTestId('menu-catalog-list')
        .props.data.map((entry: { item: { id: string } }) => entry.item.id),
    ).toEqual(['item', 'other-item']);
  });

  it('uses the live offer price when sorting by lowest price', () => {
    mockOffers = [
      {
        id: 'offer',
        code: 'SERVER_MEAL_10',
        menuItemId: 'item',
        discountType: 'FIXED_ITEM_PRICE',
        discountValue: 10,
        startsAt: '2026-01-01T00:00:00Z',
      },
    ];
    const screen = render(<MenuScreen />);
    fireEvent.press(screen.getByTestId('menu-sort'));
    fireEvent.press(screen.getByTestId('menu-sort-option-price-low'));

    expect(
      screen
        .getByTestId('menu-catalog-list')
        .props.data.map((entry: { item: { id: string } }) => entry.item.id),
    ).toEqual(['item', 'other-item']);
  });

  it('shows a backend error when highest-rated ratings cannot be loaded', async () => {
    mockLoadRatings.mockRejectedValue(new Error('network'));
    const screen = render(<MenuScreen />);
    fireEvent.press(screen.getByTestId('menu-sort'));
    await act(async () => {
      fireEvent.press(screen.getByTestId('menu-sort-option-rating-high'));
    });

    expect(
      await screen.findByText('Ratings could not be loaded from the backend.'),
    ).toBeTruthy();
    expect(
      screen
        .getByTestId('menu-catalog-list')
        .props.data.map((entry: { item: { id: string } }) => entry.item.id),
    ).toEqual(['item', 'other-item']);
  });

  it('renders the reference cart tray from cart lines and backend catalog prices', () => {
    useCartStore.setState({
      outletId: 'outlet',
      channel: 'MOBILE_PICKUP',
      lines: [
        { key: 'item', menuItemId: 'item', quantity: 2, selections: [] },
        {
          key: 'other-item',
          menuItemId: 'other-item',
          quantity: 2,
          selections: [],
        },
      ],
    });

    const screen = render(<MenuScreen />);

    expect(screen.getByTestId('menu-cart-tray')).toBeTruthy();
    expect(screen.getByText('View cart')).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('menu-view-cart').props.style),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(screen.getByTestId('menu-view-cart-icon').props.style),
    ).toMatchObject({ transform: [{ scaleX: -1 }] });
    expect(screen.getByText(/4 items/)).toBeTruthy();
    expect(
      within(screen.getByTestId('menu-cart-row-item')).getByText('2'),
    ).toBeTruthy();
    expect(
      within(screen.getByTestId('menu-cart-row-other-item')).getByText('2'),
    ).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('menu-cart-counter-item').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(screen.getByTestId('menu-cart-row-item').props.style),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(screen.getByTestId('menu-cart-name-item').props.style),
    ).toMatchObject({
      marginLeft: 0,
      marginRight: 10,
      textAlign: 'left',
      writingDirection: 'ltr',
    });
  });

  it('shows every cart line in the menu cart tray', () => {
    useCartStore.setState({
      outletId: 'outlet',
      channel: 'MOBILE_PICKUP',
      lines: [
        { key: 'line-1', menuItemId: 'item', quantity: 1, selections: [] },
        {
          key: 'line-2',
          menuItemId: 'other-item',
          quantity: 1,
          selections: [],
        },
        { key: 'line-3', menuItemId: 'item', quantity: 1, selections: [] },
        {
          key: 'line-4',
          menuItemId: 'other-item',
          quantity: 1,
          selections: [],
        },
      ],
    });

    const screen = render(<MenuScreen />);

    expect(screen.getByTestId('menu-cart-row-line-1')).toBeTruthy();
    expect(screen.getByTestId('menu-cart-row-line-2')).toBeTruthy();
    expect(screen.getByTestId('menu-cart-row-line-3')).toBeTruthy();
    expect(screen.getByTestId('menu-cart-row-line-4')).toBeTruthy();
    expect(screen.getByText(/4 items/)).toBeTruthy();
    expect(
      screen.getByTestId('menu-catalog-list').props.contentContainerStyle,
    ).toContainEqual({ paddingBottom: getMenuContentCartPadding(4) });
  });
});
