import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import {
  fireEvent,
  render,
  waitFor,
  within,
} from '@testing-library/react-native';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { router } from 'expo-router';
import { StyleSheet } from 'react-native';
import { useCartStore } from '@/features/cart/store';
import { catalogAssets } from '@/features/catalog/assets';
import { useCatalogContext } from '@/features/catalog/store';
import { CartScreen } from './CartScreen';

jest.mock('expo-router', () => ({
  router: { push: jest.fn(), back: jest.fn(), replace: jest.fn() },
}));
let mockLocale: 'ar' | 'en' = 'en';
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('@/features/catalog/use-catalog', () => ({
  useCatalog: () => ({
    data: {
      items: [
        {
          item: {
            id: 'item',
            displayNameEn: 'Server Wrap',
            displayNameAr: 'راب دجاج مشوي',
            descriptionEn: 'Fresh grilled chicken wrap',
            descriptionAr: 'راب دجاج مشوي طازج',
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
            specifications: [
              {
                id: 'size',
                nameEn: 'Size',
                nameAr: 'الحجم',
                required: false,
                minSelections: 0,
                maxSelections: 1,
              },
            ],
            specificationOptions: [
              {
                id: 'big',
                specificationId: 'size',
                nameEn: 'Big',
                nameAr: 'كبير',
                priceDelta: 2,
              },
            ],
          },
        },
      ],
    },
  }),
}));
jest.mock('@/features/catalog/use-outlets', () => ({
  useOutlets: () => ({
    data: [
      {
        id: 'outlet',
        nameEn: 'Abha Station',
        nameAr: 'محطة أبها',
        displayName: 'Abha Station',
      },
      {
        id: 'outlet-two',
        nameEn: 'Jeddah Station',
        nameAr: 'فرع جدة',
        displayName: 'Jeddah Station',
      },
    ],
  }),
}));
jest.mock('./commerce-api', () => ({
  loadPublicOffers: jest.fn(async () => ({
    content: [
      {
        id: 'summer-10',
        code: 'summer-10',
        discountType: 'PERCENTAGE',
        discountValue: '10.0000',
        titleEn: 'Summer 10% off',
        titleAr: 'خصم الصيف ١٠٪',
        descriptionEn: 'Available on this order',
      },
    ],
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
    last: true,
  })),
}));

function renderCart() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <CartScreen />
    </QueryClientProvider>,
  );
}

describe('CartScreen', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockLocale = 'en';
    useCatalogContext.setState({ outletId: 'outlet', favorites: [] });
    useCartStore.setState({
      outletId: 'outlet',
      channel: 'MOBILE_PICKUP',
      lines: [{ key: 'line', menuItemId: 'item', quantity: 2, selections: [] }],
      couponCode: undefined,
    });
  });

  it('renders the reference-style cart and navigates to checkout', () => {
    const screen = renderCart();

    expect(screen.getByTestId('cart-line-quantity-0')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(screen.getAllByText('52').length).toBeGreaterThan(0);
    expect(screen.getByText('Abha Station')).toBeTruthy();
    expect(screen.queryByText('Outlet: Abha Station')).toBeNull();
    expect(
      StyleSheet.flatten(screen.getByText('Server Wrap').props.style),
    ).toMatchObject({ fontSize: 23.76, lineHeight: 27.28 });
    expect(screen.getByTestId('cart-line-actions-0')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(
      StyleSheet.flatten(
        screen.getByText('Fresh grilled chicken wrap').props.style,
      ),
    ).toMatchObject({ fontSize: 14.3, lineHeight: 20.9 });
    expect(
      screen.getByTestId('cart-header').props.children[0].props.testID,
    ).toBe('cart-branch-selector');
    expect(screen.getByTestId('cart-header')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row-reverse',
      paddingHorizontal: 16,
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('cart-back-icon').props.style),
    ).toMatchObject({ transform: [{ scaleX: -1 }] });
    expect(screen.getByTestId('cart-line-0')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(screen.getByTestId('cart-subtotal-row')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(screen.getByTestId('cart-estimated-total-row')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(screen.getByTestId('cart-branch-selector')).toHaveStyle({
      marginLeft: '5%',
    });
    expect(screen.getByTestId('branch-selector-icon')).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('branch-selector-icon-slot').props.style,
      ),
    ).toMatchObject({
      position: 'relative',
      top: undefined,
      right: undefined,
      marginTop: 0,
      flexShrink: 0,
    });
    expect(
      StyleSheet.flatten(screen.getByText('26').props.style),
    ).toMatchObject({
      transform: [{ translateX: 10 }],
    });
    expect(
      StyleSheet.flatten(
        screen.getByLabelText('increase cart quantity').props.style,
      ),
    ).toMatchObject({ width: 23.1, height: 23.1, borderRadius: 11.9 });
    expect(
      StyleSheet.flatten(screen.getByLabelText('remove cart item').props.style),
    ).toMatchObject({
      width: 35.1,
      height: 35.1,
      borderRadius: 17.55,
      backgroundColor: '#EAF2ED',
      elevation: 7,
    });
    expect(
      screen.getByTestId('order-details-recycle-bin-icon').props,
    ).toMatchObject({
      source: catalogAssets.recycleBin,
      resizeMode: 'contain',
    });
    expect(screen.queryByTestId('coupon-input')).toBeNull();
    expect(screen.queryByText('⌄')).toBeNull();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('discount-selector-icon-slot').props.style,
      ),
    ).toMatchObject({
      top: '50%',
      marginTop: -7,
      alignItems: 'center',
      justifyContent: 'center',
    });
    expect(screen.getByTestId('continue-checkout')).toHaveStyle({
      height: 52.8,
    });
    fireEvent.press(screen.getByTestId('continue-checkout'));
    expect(router.push).toHaveBeenCalledWith('/checkout');
  });

  it('opens an item detail page when its cart image is pressed', () => {
    const screen = renderCart();

    fireEvent.press(screen.getByTestId('cart-line-image-0'));

    expect(router.push).toHaveBeenCalledWith('/menu/items/item');
  });

  it('includes specification price additions in line and cart totals', () => {
    useCartStore.setState({
      lines: [
        {
          key: 'configured-line',
          menuItemId: 'item',
          quantity: 2,
          selections: [{ specificationId: 'size', optionIds: ['big'] }],
        },
      ],
    });

    const screen = renderCart();

    expect(
      within(screen.getByTestId('cart-line-actions-0')).getByText('28'),
    ).toBeTruthy();
    expect(
      within(screen.getByTestId('cart-subtotal-row')).getByText('56'),
    ).toBeTruthy();
    expect(
      within(screen.getByTestId('cart-estimated-total-row')).getByText('56'),
    ).toBeTruthy();
  });

  it('loads available discounts into a selectable list instead of a text input', async () => {
    const screen = renderCart();
    fireEvent.press(screen.getByTestId('discount-list-trigger'));

    expect(screen.getByTestId('discount-list')).toBeTruthy();
    expect(await screen.findByText('Summer 10% off')).toBeTruthy();
    fireEvent.press(screen.getByTestId('discount-option-summer-10'));

    await waitFor(() => {
      expect(useCartStore.getState().couponCode).toBe('summer-10');
    });
    expect(screen.queryByTestId('discount-list')).toBeNull();
    expect(screen.getByText('Summer 10% off')).toBeTruthy();
    expect(
      within(screen.getByTestId('cart-discount-row')).getByText('5'),
    ).toBeTruthy();
    expect(
      within(screen.getByTestId('cart-estimated-total-row')).getByText('47'),
    ).toBeTruthy();
  });

  it('keeps a Rewards-selected offer when the cart is still empty', async () => {
    useCartStore.setState({ lines: [], couponCode: 'summer-10' });
    renderCart();

    await waitFor(() => {
      expect(useCartStore.getState().couponCode).toBe('summer-10');
    });
  });

  it('warns when the cart is below the selected offer minimum', async () => {
    const api = jest.requireMock<{
      loadPublicOffers: jest.MockedFunction<
        (menuItemIds?: readonly string[]) => Promise<unknown>
      >;
    }>('./commerce-api');
    api.loadPublicOffers.mockResolvedValueOnce({
      content: [
        {
          id: 'meal-28',
          code: 'LUQMA_MEAL_28',
          discountType: 'PERCENTAGE',
          discountValue: '10.0000',
          minimumSubtotal: '80.0000',
          titleEn: 'Meal offer',
          startsAt: '2026-01-01T00:00:00Z',
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      last: true,
    });
    useCartStore.setState({ couponCode: 'LUQMA_MEAL_28' });
    const screen = renderCart();

    expect(
      await screen.findByText(/Add items to reach SAR 80 to use this offer/),
    ).toBeTruthy();
    expect(
      within(screen.getByTestId('cart-discount-row')).getByText('—'),
    ).toBeTruthy();
    expect(useCartStore.getState().couponCode).toBe('LUQMA_MEAL_28');
  });

  it('hides item-specific discounts that do not apply to any cart item', async () => {
    const api = jest.requireMock<{
      loadPublicOffers: jest.MockedFunction<
        (menuItemIds?: readonly string[]) => Promise<unknown>
      >;
    }>('./commerce-api');
    api.loadPublicOffers.mockResolvedValueOnce({
      content: [
        {
          id: 'universal',
          code: 'UNIVERSAL',
          discountType: 'PERCENTAGE',
          discountValue: '10.0000',
          titleEn: 'Universal discount',
          menuItemId: null,
          startsAt: '2026-01-01T00:00:00Z',
        },
        {
          id: 'item-match',
          code: 'ITEM_MATCH',
          discountType: 'PERCENTAGE',
          discountValue: '10.0000',
          titleEn: 'Cart item discount',
          menuItemId: 'item',
          startsAt: '2026-01-01T00:00:00Z',
        },
        {
          id: 'other-item',
          code: 'OTHER_ITEM',
          discountType: 'PERCENTAGE',
          discountValue: '10.0000',
          titleEn: 'Other item discount',
          menuItemId: 'not-in-cart',
          startsAt: '2026-01-01T00:00:00Z',
        },
      ],
      page: 0,
      size: 20,
      totalElements: 3,
      totalPages: 1,
      last: true,
    });
    useCartStore.getState().setCouponCode('OTHER_ITEM');
    const screen = renderCart();

    fireEvent.press(screen.getByTestId('discount-list-trigger'));

    expect(await screen.findByText('Universal discount')).toBeTruthy();
    expect(screen.getByText('Cart item discount')).toBeTruthy();
    expect(screen.queryByText('Other item discount')).toBeNull();
    expect(api.loadPublicOffers).toHaveBeenCalledWith(['item']);
    await waitFor(() => {
      expect(useCartStore.getState().couponCode).toBeUndefined();
    });
  });

  it('opens available branches in place and selects one without navigating away', () => {
    const screen = renderCart();

    fireEvent.press(screen.getByTestId('outlet-toggle'));
    expect(screen.getByTestId('order-details-outlet-menu')).toHaveStyle({
      left: undefined,
      right: 0,
    });
    expect(screen.getByText('Jeddah Station')).toBeTruthy();

    fireEvent.press(screen.getByTestId('order-details-outlet-outlet-two'));

    expect(useCatalogContext.getState().outletId).toBe('outlet-two');
    expect(useCartStore.getState().outletId).toBe('outlet-two');
    expect(screen.queryByTestId('order-details-outlet-menu')).toBeNull();
    expect(router.push).not.toHaveBeenCalledWith('/location');
  });

  it('keeps the Arabic structural rows in the reference physical order', () => {
    mockLocale = 'ar';
    const screen = renderCart();

    expect(screen.getByTestId('cart-header')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row',
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('cart-back-icon').props.style),
    ).not.toHaveProperty('transform');
    expect(screen.getByTestId('cart-line-0')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row',
    });
    expect(screen.getByTestId('cart-line-actions-0')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row',
    });
    expect(screen.getByTestId('cart-line-quantity-0')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row',
      height: 40.8,
      borderRadius: 17.6,
    });
    expect(screen.getByText('راب دجاج مشوي')).toHaveStyle({
      textAlign: 'right',
      writingDirection: 'rtl',
    });
    expect(screen.getByTestId('continue-checkout')).toHaveStyle({ height: 44 });
  });
});
