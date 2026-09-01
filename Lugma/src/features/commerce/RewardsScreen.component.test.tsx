import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import { catalogAssets } from '@/features/catalog/assets';
import { useCartStore } from '@/features/cart/store';
import { useCatalogContext } from '@/features/catalog/store';
import { RewardsScreen } from './RewardsScreen';

jest.mock('expo-router', () => ({
  router: { back: jest.fn(), push: jest.fn(), replace: jest.fn() },
}));
let mockLocale = 'en';
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
const mockRewardsQueryResult: {
  data:
    | null
    | undefined
    | {
        signedIn?: boolean;
        loyalty?: {
          accountId: string;
          availablePoints: number;
          pointsBalance: number;
          walletCurrency: string;
          walletBalance: string;
          lifetimePointsEarned: number;
          lifetimePointsRedeemed: number;
          tierCode: string;
          tierName: string;
          tierNameEn: string;
          tierNameAr: string;
          nextTierPoints?: number | null;
          pointsExpiring: number;
          pointsExpiryAt?: string | null;
        };
        offers?: { content: Record<string, unknown>[] };
        loyaltyFailed?: boolean;
        offersFailed?: boolean;
      };
  isLoading: boolean;
  isError: boolean;
  refetch: jest.Mock;
} = { data: undefined, isLoading: false, isError: true, refetch: jest.fn() };
jest.mock('@tanstack/react-query', () => ({
  useQuery: () => mockRewardsQueryResult,
}));
jest.mock('@/shared/auth/session-store', () => ({ loadSession: jest.fn() }));
jest.mock('@/features/catalog/use-catalog', () => ({
  useCatalog: () => ({
    data: {
      items: [
        {
          item: {
            id: 'item',
            displayNameEn: 'Offer item',
            imageUrl: 'https://storage.example.test/item.webp',
          },
          detail: {
            prices: [
              {
                outletId: 'outlet',
                salesChannelId: 'channel',
                price: '20',
                currency: 'SAR',
                status: 'ACTIVE',
              },
            ],
            availability: [{ outletId: 'outlet', available: true }],
          },
        },
      ],
    },
  }),
}));

describe('RewardsScreen', () => {
  beforeEach(() => {
    jest.mocked(router.push).mockClear();
    jest.mocked(router.replace).mockClear();
    jest.mocked(router.back).mockClear();
    mockLocale = 'en';
    mockRewardsQueryResult.data = undefined;
    mockRewardsQueryResult.isLoading = false;
    mockRewardsQueryResult.isError = false;
    useCatalogContext.setState({ outletId: 'outlet', favorites: [] });
    useCartStore.setState({
      outletId: 'outlet',
      channel: 'MOBILE_PICKUP',
      lines: [],
      couponCode: undefined,
    });
  });

  it('keeps guests on offers until they choose to sign in', () => {
    mockRewardsQueryResult.data = {
      signedIn: false,
      offers: { content: [] },
      loyaltyFailed: false,
      offersFailed: false,
    };
    mockRewardsQueryResult.isError = false;
    const screen = render(<RewardsScreen />);
    expect(screen.getByTestId('guest-sign-in-card')).toBeTruthy();
    expect(screen.queryByText('Loyalty program')).toBeNull();
    expect(router.push).not.toHaveBeenCalledWith('/auth');
    fireEvent.press(screen.getByTestId('guest-sign-in-button'));
    expect(router.push).toHaveBeenCalledWith('/auth');
  });

  it('redirects the header return button to the menu page', () => {
    mockRewardsQueryResult.data = {
      signedIn: false,
      offers: { content: [] },
      loyaltyFailed: false,
      offersFailed: false,
    };
    mockRewardsQueryResult.isError = false;
    const screen = render(<RewardsScreen />);
    fireEvent.press(screen.getByTestId('rewards-return'));
    expect(router.replace).toHaveBeenCalledWith('/menu');
    expect(router.back).not.toHaveBeenCalled();
  });

  it('shows retryable failures instead of design-only points or prices', () => {
    mockRewardsQueryResult.data = {
      signedIn: true,
      loyaltyFailed: true,
      offersFailed: true,
    };
    mockRewardsQueryResult.isError = false;
    const screen = render(<RewardsScreen />);
    expect(
      screen.getByText(/loyalty balance could not be loaded/),
    ).toBeTruthy();
    expect(
      screen.getByText(/Published offers could not be loaded/),
    ).toBeTruthy();
    expect(screen.queryByText('1500')).toBeNull();
    fireEvent.press(screen.getAllByText('Try again')[0]!);
    expect(mockRewardsQueryResult.refetch).toHaveBeenCalled();
  });

  it('uses polished English copy, navigation direction, and compact offer pricing', () => {
    mockRewardsQueryResult.data = {
      signedIn: true,
      loyalty: {
        accountId: 'loyalty',
        availablePoints: 0,
        pointsBalance: 0,
        walletCurrency: 'SAR',
        walletBalance: '125.5000',
        lifetimePointsEarned: 0,
        lifetimePointsRedeemed: 0,
        tierCode: 'MEMBER',
        tierName: 'Member',
        tierNameEn: 'Member',
        tierNameAr: 'عضو',
        pointsExpiring: 0,
      },
      loyaltyFailed: false,
      offersFailed: false,
      offers: {
        content: [
          {
            id: 'english-offer',
            code: 'HOT_COFFEE_8',
            menuItemId: 'item',
            titleEn: 'Hot Coffee Offer',
            descriptionEn: 'Hot coffee for SAR 8.',
            discountType: 'FIXED_ITEM_PRICE',
            discountValue: '8.0000',
          },
        ],
      },
    };

    const screen = render(<RewardsScreen />);

    expect(screen.getByText('Current points')).toBeTruthy();
    expect(screen.getByText('Wallet balance')).toBeTruthy();
    expect(
      screen.getByTestId('loyalty-wallet-value').props.accessibilityLabel,
    ).toBe('125.50 SAR');
    expect(
      StyleSheet.flatten(screen.getByTestId('loyalty-wallet-card').props.style),
    ).toMatchObject({
      backgroundColor: '#EAF2ED',
      borderRadius: 28,
      flexDirection: 'row-reverse',
    });
    expect(screen.getByTestId('loyalty-wallet-icon')).toBeTruthy();
    expect(screen.queryByText('Your current points')).toBeNull();
    expect(
      StyleSheet.flatten(screen.getByTestId('rewards-header').props.style),
    ).toMatchObject({ flexDirection: 'row-reverse', direction: 'ltr' });
    expect(
      StyleSheet.flatten(screen.getByTestId('rewards-back-icon').props.style),
    ).toMatchObject({ transform: [{ scaleX: -1 }] });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-title-english-offer').props.style,
      ),
    ).toMatchObject({
      fontSize: 19.8,
      lineHeight: 29,
      textAlign: 'left',
      writingDirection: 'ltr',
    });
    expect(screen.getByText('Hot Coffee')).toBeTruthy();
    expect(screen.queryByText('Hot Coffee Offer')).toBeNull();
    expect(screen.getByText('Hot coffee for SAR 8.')).toBeTruthy();
    expect(
      screen.getByTestId('offer-description-english-offer').props,
    ).toMatchObject({ numberOfLines: 2, ellipsizeMode: 'tail' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-description-english-offer').props.style,
      ),
    ).toMatchObject({
      height: 46,
      lineHeight: 23,
      textAlignVertical: 'top',
      overflow: 'hidden',
    });
    expect(screen.getByTestId('offer-price-english-offer').props.children).toBe(
      '8',
    );
    expect(
      screen.getByTestId('offer-currency-english-offer').props.source,
    ).toBe(catalogAssets.sar);
    expect(
      screen.getByTestId('offer-discount-tag-value-english-offer').props
        .children,
    ).toBe('20');
    expect(screen.getByText('WAS')).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-discount-tag-english-offer').props.style,
      ),
    ).toMatchObject({
      width: 50.4,
      height: 36,
      borderWidth: 0,
      backgroundColor: '#EAC478',
      borderRadius: 11.7,
      shadowOffset: { width: 0, height: 8 },
      shadowRadius: 12,
      elevation: 12,
      transform: [
        { translateX: 18 },
        { translateY: -3.6 },
        { rotate: '-4deg' },
      ],
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-discount-tag-value-english-offer').props
          .style,
      ),
    ).toMatchObject({
      fontSize: 15.4,
      lineHeight: 18.7,
      textDecorationLine: 'line-through',
      textDecorationColor: '#FFF4EA',
    });
    expect(
      StyleSheet.flatten(screen.getByText('WAS').props.style),
    ).toMatchObject({
      fontSize: 8.25,
      lineHeight: 9.9,
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-price-card-english-offer').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row-reverse', direction: 'ltr', gap: 3 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-currency-english-offer').props.style,
      ),
    ).toMatchObject({ width: 21.6, height: 21.6 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-counter-english-offer').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(screen.getByTestId('loyalty-points-card').props.style),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-actions-english-offer').props.style,
      ),
    ).toMatchObject({ minHeight: 69, flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-image-button-english-offer').props.style,
      ),
    ).toMatchObject({
      width: '43%',
      aspectRatio: 1,
      alignSelf: 'center',
    });
    expect(screen.queryByText('Offer price SAR 8')).toBeNull();
    expect(screen.queryByText('offer')).toBeNull();
  });

  it('uses RTL direction and mirrors offer cards in Arabic', () => {
    mockLocale = 'ar';
    mockRewardsQueryResult.data = {
      signedIn: true,
      loyalty: {
        accountId: 'loyalty',
        availablePoints: 1500,
        pointsBalance: 1500,
        walletCurrency: 'SAR',
        walletBalance: '125.5000',
        lifetimePointsEarned: 2000,
        lifetimePointsRedeemed: 500,
        tierCode: 'GOLD',
        tierName: 'ذهبي',
        tierNameEn: 'Gold',
        tierNameAr: 'ذهبي',
        pointsExpiring: 0,
      },
      offers: {
        content: [
          {
            id: 'offer',
            code: 'ARABIC_OFFER',
            menuItemId: 'item',
            titleAr: 'عرض خاص',
            descriptionAr: 'وصف العرض',
            terms: 'تطبق الشروط والأحكام',
            discountType: 'PERCENTAGE',
            discountValue: '10.0000',
            imageUrl: 'http://127.0.0.1:8080/catalog/v1/luqma/images/01.webp',
          },
        ],
      },
    };
    const screen = render(<RewardsScreen />);

    expect(
      StyleSheet.flatten(screen.getByTestId('rewards-root').props.style),
    ).toMatchObject({ direction: 'rtl' });
    expect(
      StyleSheet.flatten(screen.getByTestId('offer-row-offer').props.style),
    ).toMatchObject({ flexDirection: 'row-reverse' });
    ['ولاء وعروض', 'برنامج ولاء:', 'عرض خاص', 'وصف العرض'].forEach((text) => {
      expect(
        StyleSheet.flatten(screen.getByText(text).props.style),
      ).toMatchObject({
        textAlign: 'right',
        writingDirection: 'rtl',
      });
    });
    ['عرض خاص', 'وصف العرض'].forEach((text) => {
      expect(
        StyleSheet.flatten(screen.getByText(text).props.style),
      ).toMatchObject({
        width: '100%',
        maxWidth: '100%',
        alignSelf: 'stretch',
      });
    });
    expect(
      screen.getByTestId('offer-description-offer').props.numberOfLines,
    ).toBeUndefined();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-description-offer').props.style,
      ).height,
    ).toBeUndefined();
    expect(
      StyleSheet.flatten(screen.getByTestId('loyalty-title-row').props.style),
    ).toMatchObject({
      width: '100%',
      direction: 'ltr',
      justifyContent: 'flex-end',
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('loyalty-title').props.style),
    ).toMatchObject({ textAlign: 'right', writingDirection: 'rtl' });
    ['loyalty-points-label', 'loyalty-points-value', 'loyalty-tier'].forEach(
      (testID) => {
        expect(
          StyleSheet.flatten(screen.getByTestId(testID).props.style),
        ).toMatchObject({
          width: '100%',
          textAlign: 'center',
          writingDirection: 'rtl',
          alignSelf: 'stretch',
        });
      },
    );
    expect(
      screen.getByTestId('loyalty-policy-link').props.accessibilityLabel,
    ).toBe('عرض سياسة برنامج الولاء');
    expect(
      StyleSheet.flatten(
        screen.getByTestId('loyalty-information-icon').props.style,
      ),
    ).toMatchObject({ width: 79, height: 79 });
    expect(
      StyleSheet.flatten(screen.getByTestId('loyalty-points-icon').props.style),
    ).toMatchObject({ width: 90.85, height: 90.85 });
    expect(
      StyleSheet.flatten(screen.getByTestId('loyalty-points-card').props.style),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row' });
    expect(screen.getByText('رصيد المحفظة')).toBeTruthy();
    expect(
      screen.getByTestId('loyalty-wallet-value').props.accessibilityLabel,
    ).toBe('١٢٥٫٥٠ ر.س.');
    expect(
      StyleSheet.flatten(
        screen.getByTestId('loyalty-wallet-value').props.style,
      ),
    ).toMatchObject({ justifyContent: 'flex-end' });
    expect(
      StyleSheet.flatten(screen.getByTestId('loyalty-wallet-card').props.style),
    ).toMatchObject({
      backgroundColor: '#EAF2ED',
      borderRadius: 28,
      flexDirection: 'row',
    });
    fireEvent.press(screen.getByTestId('loyalty-policy-link'));
    expect(router.push).toHaveBeenCalledWith('/legal?type=LOYALTY_PROGRAM');
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-image-button-offer').props.style,
      ),
    ).toMatchObject({
      width: '43%',
      aspectRatio: 1,
      alignSelf: 'flex-end',
    });
    expect(screen.getByTestId('offer-image-offer').props).toMatchObject({
      recyclingKey: 'item:640:https://storage.example.test/item.webp',
      cachePolicy: 'memory-disk',
      source: {
        uri: 'https://storage.example.test/item.webp',
        cacheKey: 'item:640:https://storage.example.test/item.webp',
      },
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('offer-row-offer').props.style),
    ).toMatchObject({
      padding: 13,
      borderRadius: 28,
      alignItems: 'flex-end',
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('offer-actions-offer').props.style),
    ).toMatchObject({ alignItems: 'flex-end' });
    expect(
      StyleSheet.flatten(screen.getByTestId('offer-row-offer').props.style),
    ).not.toHaveProperty('minHeight');
    expect(
      screen.getByTestId('apply-offer-offer').props.accessibilityLabel,
    ).toBe('إضافة صنف العرض');
    expect(screen.getByTestId('offer-price-offer').props.children).toBe('10٪');
    expect(
      screen.getByTestId('offer-discount-tag-value-offer').props.children,
    ).toBe('10٪');
    expect(
      screen.getByTestId('offer-discount-tag-offer').props.accessibilityLabel,
    ).toBe('خصم 10٪');
    expect(screen.queryByText('خصم 10٪')).toBeNull();
    expect(screen.queryByText('العرض')).toBeNull();
    expect(screen.getByTestId('offer-quantity-offer').props.children).toBe(0);
    expect(
      screen.getByTestId('remove-offer-offer').props.accessibilityState,
    ).toEqual({ disabled: true });
    fireEvent.press(screen.getByTestId('apply-offer-offer'));
    expect(screen.getByTestId('offer-quantity-offer').props.children).toBe(1);
    expect(useCartStore.getState().lines).toMatchObject([
      { key: 'catalog:item', menuItemId: 'item', quantity: 1 },
    ]);
    expect(useCartStore.getState().couponCode).toBe('ARABIC_OFFER');
    fireEvent.press(screen.getByTestId('apply-offer-offer'));
    expect(screen.getByTestId('offer-quantity-offer').props.children).toBe(2);
    fireEvent.press(screen.getByTestId('remove-offer-offer'));
    fireEvent.press(screen.getByTestId('remove-offer-offer'));
    expect(screen.getByTestId('offer-quantity-offer').props.children).toBe(0);
    expect(useCartStore.getState().lines).toEqual([]);
    expect(useCartStore.getState().couponCode).toBeUndefined();
    expect(router.push).not.toHaveBeenCalledWith('/cart');
  });

  it('uses the menu currency icon and only the numeric price in Arabic', () => {
    mockLocale = 'ar';
    mockRewardsQueryResult.data = {
      signedIn: false,
      loyaltyFailed: false,
      offersFailed: false,
      offers: {
        content: [
          {
            id: 'fixed-offer',
            code: 'FIXED_OFFER',
            menuItemId: 'item',
            titleAr: 'عرض ثابت',
            descriptionAr: 'وصف العرض',
            discountType: 'FIXED_ITEM_PRICE',
            discountValue: '28.0000',
          },
        ],
      },
    };

    const screen = render(<RewardsScreen />);

    expect(screen.getByTestId('offer-price-fixed-offer').props.children).toBe(
      '28',
    );
    expect(screen.getByTestId('offer-currency-fixed-offer').props.source).toBe(
      catalogAssets.sar,
    );
    expect(
      screen.getByTestId('offer-discount-tag-value-fixed-offer').props.children,
    ).toBe('20');
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-discount-tag-fixed-offer').props.style,
      ),
    ).toMatchObject({
      top: -22,
      right: -8,
      width: 50.4,
      height: 36,
      transform: [
        { translateX: 18 },
        { translateY: -3.6 },
        { rotate: '-4deg' },
      ],
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-price-card-fixed-offer').props.style,
      ),
    ).toMatchObject({
      width: 84,
      height: 54.6,
      borderRadius: 34,
      flexDirection: 'row',
      direction: 'ltr',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-counter-fixed-offer').props.style,
      ),
    ).toMatchObject({
      minWidth: 84.8,
      maxWidth: 100.8,
      height: 35.84,
      borderRadius: 14.08,
      flexDirection: 'row',
      direction: 'ltr',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('apply-offer-fixed-offer').props.style,
      ),
    ).toMatchObject({
      width: 28.16,
      height: 28.16,
      borderRadius: 14.08,
      backgroundColor: '#08764F',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('remove-offer-fixed-offer').props.style,
      ),
    ).toMatchObject({ width: 28.16, height: 28.16 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-plus-symbol-fixed-offer').props.style,
      ),
    ).toMatchObject({ fontSize: 24.96, lineHeight: 27.52 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-minus-symbol-fixed-offer').props.style,
      ),
    ).toMatchObject({ fontSize: 20.48, lineHeight: 24.32 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('offer-quantity-fixed-offer').props.style,
      ),
    ).toMatchObject({ fontSize: 25.6, lineHeight: 30.4 });
    expect(screen.queryByText('سعر العرض 28 ر.س')).toBeNull();
    expect(screen.queryByText('العرض')).toBeNull();
    expect(
      screen.getByTestId('offer-quantity-fixed-offer').props.children,
    ).toBe(0);
  });

  it('opens the offered item page when the item image is pressed', () => {
    mockRewardsQueryResult.data = {
      signedIn: false,
      offersFailed: false,
      offers: {
        content: [
          {
            id: 'offer',
            code: 'ITEM_OFFER',
            menuItemId: 'item',
            menuItemIds: ['item'],
            titleEn: 'Special offer',
            descriptionEn: 'Offer description',
            discountType: 'PERCENTAGE',
            discountValue: '10.0000',
          },
        ],
      },
    };

    const screen = render(<RewardsScreen />);
    expect(
      screen.getByTestId('offer-discount-tag-value-offer').props.children,
    ).toBe('10%');
    expect(screen.getByTestId('offer-image-offer').props.source).toEqual(
      expect.objectContaining({
        uri: 'https://storage.example.test/item.webp',
      }),
    );
    fireEvent.press(screen.getByTestId('offer-image-button-offer'));
    expect(router.push).toHaveBeenCalledWith('/menu/items/item');
  });

  it('always uses the default image for multi-item offers', () => {
    mockRewardsQueryResult.data = {
      signedIn: false,
      offersFailed: false,
      offers: {
        content: [
          {
            id: 'multi-item',
            code: 'MEAL_DEAL',
            menuItemId: 'item',
            menuItemIds: ['item', 'drink'],
            titleEn: 'Meal deal',
            descriptionEn: 'Discount on selected items',
            imageUrl: 'https://storage.example.test/irrelevant-offer.webp',
            discountType: 'PERCENTAGE',
            discountValue: '10',
          },
        ],
      },
    };

    const screen = render(<RewardsScreen />);

    expect(screen.getByTestId('offer-image-multi-item').props.source).toBe(
      catalogAssets.rewards.defaultOffer,
    );
    fireEvent.press(screen.getByTestId('offer-image-button-multi-item'));
    expect(router.push).not.toHaveBeenCalled();
  });

  it('does not navigate from an offer image that is not tied to a menu item', () => {
    mockRewardsQueryResult.data = {
      signedIn: false,
      offersFailed: false,
      offers: {
        content: [
          {
            id: 'storewide',
            code: 'STOREWIDE',
            titleEn: 'Storewide offer',
            descriptionEn: 'All items',
            imageUrl: 'https://storage.example.test/irrelevant-offer.webp',
          },
        ],
      },
    };

    const screen = render(<RewardsScreen />);
    expect(screen.getByTestId('offer-image-storewide').props.source).toBe(
      catalogAssets.rewards.defaultOffer,
    );
    fireEvent.press(screen.getByTestId('offer-image-button-storewide'));
    expect(router.push).not.toHaveBeenCalled();
  });

  it('keeps Arabic guest and loading copy RTL without mixed LTR text', () => {
    mockLocale = 'ar';
    mockRewardsQueryResult.isLoading = true;
    mockRewardsQueryResult.data = {
      signedIn: false,
      offers: { content: [] },
      offersFailed: false,
    };

    const screen = render(<RewardsScreen />);

    [
      'جارٍ التحميل…',
      'سجل الدخول إلى حسابك للوصول إلى بياناتك.',
      'تسجيل الدخول',
    ].forEach((text) => {
      expect(
        StyleSheet.flatten(screen.getByText(text).props.style),
      ).toMatchObject({
        textAlign: 'right',
        writingDirection: 'rtl',
      });
    });
    expect(screen.queryByText(/Loading/)).toBeNull();
  });
});
