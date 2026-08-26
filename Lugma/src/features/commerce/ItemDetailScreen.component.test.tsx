import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { router } from 'expo-router';
import { Image, StyleSheet } from 'react-native';
import { useCartStore } from '@/features/cart/store';
import { catalogAssets } from '@/features/catalog/assets';
import { useCatalogContext } from '@/features/catalog/store';
import { ItemDetailScreen } from './ItemDetailScreen';

let mockParams: { id: string; returnTo?: string } = { id: 'item' };
let mockOffers: Record<string, unknown>[] = [];
let mockLocale: 'ar' | 'en' = 'en';
let mockItemAvailable = true;
let mockModifierGroups: Record<string, unknown>[] = [];
let mockModifiers: Record<string, unknown>[] = [];
let mockRatingsFeed: { average?: number | string; total?: number } | undefined =
  { average: 4.5, total: 12 };
jest.mock('expo-router', () => ({
  router: { push: jest.fn(), back: jest.fn(), replace: jest.fn() },
  useLocalSearchParams: () => mockParams,
}));
jest.mock('expo-crypto', () => ({
  randomUUID: () => 'test-idempotency-key',
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('./use-public-offers', () => ({
  usePublicOffers: () => ({ data: { content: mockOffers } }),
}));
jest.mock('@tanstack/react-query', () => ({
  useQuery: () => ({
    data: mockRatingsFeed,
    isLoading: false,
    isError: false,
  }),
}));
jest.mock('@/features/catalog/use-catalog', () => ({
  useCatalog: () => ({
    data: {
      outletIds: ['outlet'],
      categories: [],
      items: [
        {
          item: {
            id: 'item',
            brandId: 'brand',
            displayNameEn: 'Server Wrap',
            displayNameAr: 'راب الخادم',
            nameAr: 'راب الخادم',
            descriptionAr: 'وصف الصنف',
            estimatedPrepMinutes: 12,
          },
          detail: {
            prices: [
              {
                outletId: 'outlet',
                salesChannelId: 'channel',
                price: '26',
                currency: 'SAR',
                status: 'ACTIVE',
              },
            ],
            specifications: [
              {
                id: 'bread',
                nameEn: 'Bread',
                nameAr: 'الخبز',
                required: true,
                minSelections: 1,
                maxSelections: 2,
              },
            ],
            specificationOptions: [
              {
                id: 'white',
                specificationId: 'bread',
                nameEn: 'White',
                priceDelta: 2,
              },
              {
                id: 'brown',
                specificationId: 'bread',
                nameEn: 'Brown',
                nameAr: 'أسمر',
                priceDelta: 1,
              },
            ],
            modifierGroups: mockModifierGroups,
            modifiers: mockModifiers,
            availability: [
              { outletId: 'outlet', available: mockItemAvailable },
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

describe('ItemDetailScreen', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockLocale = 'en';
    mockParams = { id: 'item' };
    mockOffers = [];
    mockItemAvailable = true;
    mockModifierGroups = [];
    mockModifiers = [];
    mockRatingsFeed = { average: 4.5, total: 12 };
    useCatalogContext.setState({ outletId: 'outlet', favorites: [] });
    useCartStore.setState({
      outletId: 'outlet',
      channel: 'MOBILE_PICKUP',
      lines: [],
    });
  });
  it('stacks specification cards vertically at full width', () => {
    const screen = render(<ItemDetailScreen />);

    expect(
      StyleSheet.flatten(
        screen.getByTestId('item-customization-groups').props.style,
      ),
    ).toMatchObject({
      width: '100%',
      flexDirection: 'column',
      alignItems: 'stretch',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('item-specification-card-bread').props.style,
      ),
    ).toMatchObject({ width: '100%', flexGrow: 0 });
  });
  it('stacks specification options as full-width rows', () => {
    const screen = render(<ItemDetailScreen />);

    expect(screen.getByText('+2')).toBeTruthy();

    for (const option of ['white', 'brown']) {
      expect(
        StyleSheet.flatten(
          screen.getByTestId(`item-specification-option-${option}`).props.style,
        ),
      ).toMatchObject({
        width: '100%',
        flexGrow: 0,
        alignSelf: 'stretch',
      });
    }
  });
  it('renders modifier groups with the same card and option design as specifications', () => {
    mockModifierGroups = [
      {
        id: 'salt',
        nameEn: 'Salt',
        nameAr: 'ملح',
        required: false,
        minSelections: 0,
        maxSelections: 1,
      },
    ];
    mockModifiers = [
      { id: 'little', modifierGroupId: 'salt', nameEn: 'Little' },
      { id: 'medium', modifierGroupId: 'salt', nameEn: 'Medium' },
      { id: 'alot', modifierGroupId: 'salt', nameEn: 'A lot' },
    ];

    const screen = render(<ItemDetailScreen />);

    expect(
      screen.getByTestId('item-modifier-group-title-salt'),
    ).toHaveTextContent('Salt');
    expect(
      StyleSheet.flatten(
        screen.getByTestId('item-modifier-group-salt').props.style,
      ),
    ).toEqual(
      StyleSheet.flatten(
        screen.getByTestId('item-specification-card-bread').props.style,
      ),
    );
    for (const option of ['little', 'medium', 'alot']) {
      const button = screen.getByTestId(`item-modifier-option-${option}`);
      expect(button.findAllByType(Image)).toHaveLength(0);
      expect(StyleSheet.flatten(button.props.style)).toMatchObject({
        width: '100%',
        flexGrow: 0,
        alignSelf: 'stretch',
        minHeight: 39,
        borderRadius: 20,
        elevation: 7,
      });
    }
  });
  it('keeps an optional single-choice modifier unselected by default and replaces its selection', () => {
    mockModifierGroups = [
      {
        id: 'salt',
        nameEn: 'Salt',
        required: false,
        minSelections: 0,
        maxSelections: 1,
      },
    ];
    mockModifiers = [
      { id: 'little', modifierGroupId: 'salt', nameEn: 'Little' },
      { id: 'medium', modifierGroupId: 'salt', nameEn: 'Medium' },
      { id: 'alot', modifierGroupId: 'salt', nameEn: 'A lot' },
    ];

    const screen = render(<ItemDetailScreen />);
    const little = screen.getByTestId('item-modifier-option-little');
    const medium = screen.getByTestId('item-modifier-option-medium');

    expect(little.props.accessibilityState).toEqual({ selected: false });
    expect(medium.props.accessibilityState).toEqual({ selected: false });
    fireEvent.press(little);
    expect(
      screen.getByTestId('item-modifier-option-little').props
        .accessibilityState,
    ).toEqual({ selected: true });
    fireEvent.press(screen.getByTestId('item-modifier-option-medium'));
    expect(
      screen.getByTestId('item-modifier-option-little').props
        .accessibilityState,
    ).toEqual({ selected: false });
    expect(
      screen.getByTestId('item-modifier-option-medium').props
        .accessibilityState,
    ).toEqual({ selected: true });
  });
  it('keeps the item image container square at its full existing width', () => {
    const screen = render(<ItemDetailScreen />);
    expect(
      StyleSheet.flatten(
        screen.getByTestId('item-photo-container').props.style,
      ),
    ).toMatchObject({ width: '100%', aspectRatio: 1 });
  });
  it('orders the English header back, logo, cart and uses the English logo', () => {
    const screen = render(<ItemDetailScreen />);

    expect(screen.getByTestId('item-detail-header')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(screen.getByTestId('item-detail-logo').props.source).toBe(
      catalogAssets.logoEnglish,
    );
    expect(screen.getByTestId('item-detail-back-icon')).toHaveStyle({
      width: 55,
      height: 55,
      transform: [{ scaleX: -1 }],
    });
  });
  it('places the English favorite button on the right side of the image', () => {
    const screen = render(<ItemDetailScreen />);

    expect(screen.getByTestId('item-favorite-button')).toHaveStyle({
      left: undefined,
      right: 13,
    });
  });
  it('orders the English cart card text, counter, then price', () => {
    const screen = render(<ItemDetailScreen />);

    expect(screen.getByTestId('item-cart-card')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
  });
  it('places subtract left and add right in the English quantity counter', () => {
    const screen = render(<ItemDetailScreen />);

    expect(
      StyleSheet.flatten(
        screen.getByTestId('item-quantity-counter').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row-reverse' });
  });
  it('shows the published item average instead of a static dash', () => {
    const rated = render(<ItemDetailScreen />);
    expect(rated.getByTestId('item-rating-card-value').props.children).toBe(
      '4.5',
    );
    fireEvent.press(rated.getByTestId('item-rating-card'));
    expect(router.push).toHaveBeenCalledWith('/menu/items/item/reviews');
    rated.unmount();

    mockRatingsFeed = { average: 0, total: 0 };
    const empty = render(<ItemDetailScreen />);
    expect(empty.getByTestId('item-rating-card-value').props.children).toBe(
      '—',
    );
  });
  it('requires server-published choices and stores only cart inputs', () => {
    const screen = render(<ItemDetailScreen />);
    expect(screen.getByText('Server Wrap')).toBeTruthy();
    expect(
      screen.getByTestId('add-item-to-cart').props.accessibilityState
        ?.disabled ?? screen.getByTestId('add-item-to-cart').props.disabled,
    ).toBeTruthy();
    fireEvent.press(screen.getByText('White'));
    fireEvent.press(screen.getByTestId('add-item-to-cart'));
    expect(useCartStore.getState().lines[0]?.selections[0]?.optionIds).toEqual([
      'white',
    ]);
    expect(router.push).not.toHaveBeenCalledWith('/cart');
    expect(screen.getByText('Update cart')).toBeTruthy();
  });
  it('supports the reusable group minimum and maximum selection contract', () => {
    const screen = render(<ItemDetailScreen />);

    fireEvent.press(screen.getByText('White'));
    fireEvent.press(screen.getByText('Brown'));
    fireEvent.press(screen.getByTestId('add-item-to-cart'));

    expect(useCartStore.getState().lines[0]?.selections).toEqual([
      { specificationId: 'bread', optionIds: ['white', 'brown'] },
    ]);
  });
  it('uses one green check icon for availability without a separate sign', () => {
    const screen = render(<ItemDetailScreen />);

    expect(screen.getByTestId('item-availability-check-icon')).toBeTruthy();
    expect(screen.queryByTestId('item-availability-x-icon')).toBeNull();
    expect(screen.queryByText('✓')).toBeNull();
    expect(screen.queryByText('×')).toBeNull();
  });
  it('replaces the availability icon with a red X when unavailable', () => {
    mockItemAvailable = false;
    const screen = render(<ItemDetailScreen />);
    const icon = screen.getByTestId('item-availability-x-icon');

    expect(StyleSheet.flatten(icon.props.style)).toMatchObject({
      backgroundColor: '#D73535',
      borderRadius: 15,
    });
    expect(screen.queryByTestId('item-availability-check-icon')).toBeNull();
    expect(screen.getByText('Unavailable')).toBeTruthy();
    expect(screen.queryByText('×')).toBeNull();
  });
  it('reflects and updates the matching real cart line without duplicates', () => {
    useCartStore.setState({
      outletId: 'outlet',
      channel: 'MOBILE_PICKUP',
      lines: [
        {
          key: 'catalog:item:white',
          menuItemId: 'item',
          quantity: 3,
          selections: [{ specificationId: 'bread', optionIds: ['white'] }],
        },
      ],
    });
    const screen = render(<ItemDetailScreen />);

    fireEvent.press(screen.getByText('White'));
    expect(screen.getByTestId('item-cart-quantity').props.children).toBe(3);
    expect(screen.getByTestId('item-cart-total').props.children).toBe('84');
    expect(screen.getByText('Update cart')).toBeTruthy();

    fireEvent.press(screen.getByLabelText('increase item quantity'));
    fireEvent.press(screen.getByTestId('add-item-to-cart'));
    expect(useCartStore.getState().lines).toHaveLength(1);
    expect(useCartStore.getState().lines[0]?.quantity).toBe(4);
  });
  it('shows the linked offer and applies its code when adding the item', () => {
    mockOffers = [
      {
        id: 'offer',
        code: 'SERVER_WRAP_21',
        menuItemId: 'item',
        titleEn: 'Server Wrap special',
        discountType: 'FIXED_ITEM_PRICE',
        discountValue: 21,
        startsAt: '2026-01-01T00:00:00Z',
      },
    ];
    const screen = render(<ItemDetailScreen />);

    expect(screen.getByTestId('item-offer-banner')).toBeTruthy();
    expect(screen.getByTestId('item-offer-price').props.children).toEqual([
      '21',
      ' ',
      'SAR',
    ]);
    expect(screen.getByTestId('item-regular-price').props.children).toBe('26');
    fireEvent.press(screen.getByText('White'));
    expect(screen.getByTestId('item-cart-total').props.children).toBe('21');
    fireEvent.press(screen.getByTestId('add-item-to-cart'));
    expect(useCartStore.getState().couponCode).toBe('SERVER_WRAP_21');
  });
  it('returns home-search item visits to the menu screen', () => {
    mockParams = { id: 'item', returnTo: 'menu' };
    const screen = render(<ItemDetailScreen />);
    fireEvent.press(screen.getByLabelText('Back'));
    expect(router.replace).toHaveBeenCalledWith('/menu');
    expect(router.back).not.toHaveBeenCalled();
  });
  it('right-aligns Arabic edge copy while preserving centered card labels', () => {
    mockLocale = 'ar';
    mockOffers = [
      {
        id: 'offer',
        code: 'ARABIC_OFFER',
        menuItemId: 'item',
        titleAr: 'عرض خاص',
        discountType: 'FIXED_ITEM_PRICE',
        discountValue: 21,
        startsAt: '2026-01-01T00:00:00Z',
      },
    ];
    const screen = render(<ItemDetailScreen />);
    expect(screen.getByTestId('item-detail-back-icon')).not.toHaveStyle({
      transform: [{ scaleX: -1 }],
    });

    for (const card of [
      'item-summary-card',
      'item-customize-card',
      'item-specification-card-bread',
    ]) {
      expect(
        StyleSheet.flatten(screen.getByTestId(card).props.style),
      ).toMatchObject({
        direction: 'rtl',
        alignItems: 'stretch',
      });
    }
    expect(
      StyleSheet.flatten(screen.getByTestId('item-description').props.style),
    ).toMatchObject({
      maxWidth: '100%',
      textAlign: 'right',
      writingDirection: 'rtl',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('item-description-row').props.style,
      ),
    ).toMatchObject({
      width: '100%',
      direction: 'ltr',
      flexDirection: 'row',
      justifyContent: 'flex-end',
    });
    for (const title of [
      'item-name-title',
      'item-customize-title',
      'item-specification-title-bread',
    ]) {
      expect(
        StyleSheet.flatten(screen.getByTestId(title).props.style),
      ).toMatchObject({
        width: '100%',
        alignSelf: 'flex-end',
        textAlign: 'right',
        writingDirection: 'rtl',
      });
      expect(
        StyleSheet.flatten(screen.getByTestId(`${title}-row`).props.style),
      ).toMatchObject({
        width: '100%',
        direction: 'ltr',
        flexDirection: 'row',
        justifyContent: 'flex-end',
      });
    }
    expect(
      StyleSheet.flatten(screen.getByText('عرض خاص').props.style),
    ).toMatchObject({ textAlign: 'right', writingDirection: 'rtl' });
    expect(
      StyleSheet.flatten(screen.getByText('السعر').props.style),
    ).not.toMatchObject({ textAlign: 'right' });
    expect(
      StyleSheet.flatten(screen.getByText('خيار').props.style),
    ).not.toMatchObject({ textAlign: 'right' });
  });

  it('keeps the item description left-aligned in English only', () => {
    mockLocale = 'en';
    const screen = render(<ItemDetailScreen />);

    expect(
      StyleSheet.flatten(screen.getByTestId('item-description').props.style),
    ).toMatchObject({
      width: '100%',
      textAlign: 'left',
      writingDirection: 'ltr',
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('item-description').props.style),
    ).not.toMatchObject({ textAlign: 'right' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('item-description-row').props.style,
      ),
    ).toMatchObject({ justifyContent: 'flex-start' });
  });
});
