import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { act, fireEvent, render, waitFor } from '@testing-library/react-native';
import { Modal, StyleSheet } from 'react-native';
import { router } from 'expo-router';
import {
  loadOrder,
  type CustomerOrderDetail,
  type CustomerReorderQuote,
} from './commerce-api';
import { OrderHistoryScreen } from './OrderHistoryScreen';
import { catalogAssets } from '@/features/catalog/assets';

const mockLoadReorderQuote =
  jest.fn<(orderId: string) => Promise<CustomerReorderQuote>>();

jest.mock('expo-router', () => ({
  router: { back: jest.fn(), push: jest.fn(), replace: jest.fn() },
}));
let mockLocale: 'ar' | 'en' = 'en';
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('./commerce-api', () => ({
  loadOrder: jest.fn(),
  loadOrderHistory: jest.fn(),
  loadReorderQuote: (orderId: string) => mockLoadReorderQuote(orderId),
}));
const mockOrdersQueryResult: {
  data: null | {
    content: {
      id: string;
      status: string;
      grandTotal: string;
      currency: string;
      placedAt: string;
      firstItemMenuItemId?: string;
      firstItemImageFileId?: string;
    }[];
  };
  isLoading: boolean;
  isError: boolean;
} = {
  data: {
    content: [
      {
        id: 'LQ-COMPLETE',
        status: 'COMPLETED',
        grandTotal: '35.00',
        currency: 'SAR',
        placedAt: '2024-05-18T10:12:00Z',
        firstItemMenuItemId: 'ITEM-CHICKEN-BURGER',
        firstItemImageFileId: '/catalog/v1/luqma/images/01.webp',
      },
      {
        id: 'LQ-CURRENT',
        status: 'PREPARING',
        grandTotal: '50.00',
        currency: 'SAR',
        placedAt: '2024-05-19T10:12:00Z',
        firstItemMenuItemId: 'ITEM-PIZZA',
        firstItemImageFileId: '/catalog/v1/luqma/images/02.webp',
      },
    ],
  },
  isLoading: false,
  isError: false,
};

jest.mock('@tanstack/react-query', () => ({
  useQuery: () => mockOrdersQueryResult,
}));
jest.mock('@/features/catalog/use-catalog', () => ({
  useCatalog: () => ({
    data: {
      items: [
        {
          item: {
            id: 'ITEM-CHICKEN-BURGER',
            imageFileId: '/catalog/v1/luqma/images/01.webp',
          },
        },
        {
          item: {
            id: 'ITEM-PIZZA',
            imageFileId: '/catalog/v1/luqma/images/02.webp',
          },
        },
        {
          item: {
            id: 'ITEM-1',
            imageFileId: '/catalog/v1/luqma/images/burger.webp',
            displayNameEn: 'Chicken Burger',
            displayNameAr: 'برجر دجاج',
          },
        },
        {
          item: {
            id: 'ITEM-2',
            imageFileId: '/catalog/v1/luqma/images/fries.webp',
            displayNameEn: 'French Fries',
            displayNameAr: 'بطاطس مقلية',
          },
        },
      ],
    },
  }),
}));
jest.mock('@/shared/auth/session-store', () => ({ loadSession: jest.fn() }));

describe('OrderHistoryScreen', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockLocale = 'en';
  });

  it('pins the Arabic header to cart-left and menu-logo-right physical order', () => {
    mockLocale = 'ar';
    const screen = render(<OrderHistoryScreen />);
    const header = screen.getByTestId('order-history-header');
    expect(StyleSheet.flatten(header.props.style)).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row',
    });
    expect(header.props.children[0].props.testID).toBe('order-history-cart');
    expect(header.props.children[2].props.testID).toBe('order-history-logo');
    expect(screen.queryByTestId('order-history-return')).toBeNull();
    expect(screen.queryByLabelText('رجوع')).toBeNull();
    expect(
      StyleSheet.flatten(screen.getByTestId('order-history-logo').props.style),
    ).toMatchObject({ width: 135, height: 92 });
    expect(screen.getByTestId('order-history-logo').props.resizeMode).toBe(
      'contain',
    );
    mockLocale = 'en';
  });

  it('uses the English logo on the left and cart on the right', () => {
    const screen = render(<OrderHistoryScreen />);

    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-history-header').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(screen.getByTestId('order-history-logo').props.source).toBe(
      catalogAssets.logoEnglish,
    );
  });

  it('reverses every affected English order-history group and preserves LTR text', () => {
    const screen = render(<OrderHistoryScreen />);

    for (const testID of [
      'order-history-header',
      'order-history-search-bar',
      'orders-all',
      'orders-completed',
      'orders-current',
      'orders-cancelled',
      'order-history-top-LQ-COMPLETE',
      'order-history-actions-LQ-COMPLETE',
    ]) {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        direction: 'ltr',
        flexDirection: 'row-reverse',
      });
    }

    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-history-filters').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row' });
    expect(
      screen
        .getByTestId('order-history-filters')
        .props.children.map(
          (child: { props: { testID: string } }) => child.props.testID,
        ),
    ).toEqual([
      'orders-all',
      'orders-completed',
      'orders-current',
      'orders-cancelled',
    ]);

    expect(
      StyleSheet.flatten(screen.getByTestId('order-search').props.style),
    ).toMatchObject({ textAlign: 'left' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-history-filters').props.style,
      ),
    ).toMatchObject({ gap: 12 });
    for (const testID of [
      'orders-all',
      'orders-completed',
      'orders-current',
      'orders-cancelled',
    ]) {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        paddingHorizontal: 14,
        gap: 10,
      });
    }
  });

  it('keeps every affected Arabic order-history group in its existing physical order', () => {
    mockLocale = 'ar';
    const screen = render(<OrderHistoryScreen />);

    for (const testID of [
      'order-history-header',
      'order-history-search-bar',
      'order-history-filters',
      'orders-all',
      'orders-completed',
      'orders-current',
      'orders-cancelled',
      'order-history-top-LQ-COMPLETE',
      'order-history-actions-LQ-COMPLETE',
    ]) {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        flexDirection: 'row',
      });
    }

    expect(
      StyleSheet.flatten(screen.getByTestId('order-search').props.style),
    ).toMatchObject({ textAlign: 'right' });
  });

  it('uses half of the previous top inset above the header', () => {
    const screen = render(<OrderHistoryScreen />);

    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-history-scroll').props.contentContainerStyle,
      ),
    ).toMatchObject({ paddingTop: 8, paddingHorizontal: 16 });
  });

  it('reduces the visual gap between the header and search bar by thirty percent', () => {
    const screen = render(<OrderHistoryScreen />);

    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-history-search-bar').props.style,
      ),
    ).toMatchObject({ marginTop: -3 });
  });

  it('gives the elevated status cards enough internal room to render their shadows', () => {
    const screen = render(<OrderHistoryScreen />);

    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-history-filter-scroller').props
          .contentContainerStyle,
      ),
    ).toMatchObject({ paddingHorizontal: 12, paddingVertical: 12 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-history-filter-scroller').props.style,
      ),
    ).toMatchObject({ marginVertical: 2 });
  });

  it('opens the cart from the order-history header', () => {
    const screen = render(<OrderHistoryScreen />);

    fireEvent.press(screen.getByTestId('order-history-cart'));

    expect(router.push).toHaveBeenCalledWith('/cart');
  });

  it('keeps guests on order history until they choose to sign in', () => {
    const previous = mockOrdersQueryResult.data;
    mockOrdersQueryResult.data = null;
    const screen = render(<OrderHistoryScreen />);
    expect(screen.getByTestId('guest-sign-in-card')).toBeTruthy();
    expect(screen.queryByTestId('order-search')).toBeNull();
    expect(router.push).not.toHaveBeenCalledWith('/auth');
    fireEvent.press(screen.getByTestId('guest-sign-in-button'));
    expect(router.push).toHaveBeenCalledWith('/auth');
    mockOrdersQueryResult.data = previous;
  });

  it('filters live order history and connects receipt navigation', () => {
    const screen = render(<OrderHistoryScreen />);
    expect(screen.getByText(/LQ-COMPLETE/)).toBeTruthy();
    fireEvent.press(screen.getByTestId('orders-current'));
    expect(screen.queryByText(/LQ-COMPLETE/)).toBeNull();
    expect(screen.getByText(/LQ-CURRENT/)).toBeTruthy();
    fireEvent.press(screen.getByLabelText('Receipt'));
    expect(router.push).toHaveBeenCalledWith('/orders/LQ-CURRENT');
  });

  it('uses the first ordered item image for every history card', () => {
    const screen = render(<OrderHistoryScreen />);

    const completedImage = screen.getByTestId(
      'order-history-image-LQ-COMPLETE',
    );
    const currentImage = screen.getByTestId('order-history-image-LQ-CURRENT');

    expect(completedImage.props.source.uri).toContain('/01.webp');
    expect(currentImage.props.source.uri).toContain('/02.webp');
    expect(completedImage.props.source.uri).not.toBe(
      currentImage.props.source.uri,
    );
    expect(StyleSheet.flatten(completedImage.props.style)).toMatchObject({
      width: 145,
      height: 145,
      flexShrink: 0,
    });
  });

  it('opens order details when either current or completed order image is pressed', () => {
    const screen = render(<OrderHistoryScreen />);

    fireEvent.press(screen.getByTestId('order-history-image-link-LQ-COMPLETE'));
    expect(router.push).toHaveBeenCalledWith('/orders/LQ-COMPLETE');

    fireEvent.press(screen.getByTestId('order-history-image-link-LQ-CURRENT'));
    expect(router.push).toHaveBeenCalledWith('/orders/LQ-CURRENT');
  });

  it('shows the authoritative total and currency on every order card', () => {
    const screen = render(<OrderHistoryScreen />);

    expect(
      screen.getByTestId('order-history-total-LQ-COMPLETE').props.children,
    ).toEqual(['Total: ', '35.00', ' ', 'SAR']);
    expect(
      screen.getByTestId('order-history-total-LQ-CURRENT').props.children,
    ).toEqual(['Total: ', '50.00', ' ', 'SAR']);
  });

  it('requests a fresh server quote and continues a reorder to checkout', async () => {
    mockLoadReorderQuote.mockResolvedValueOnce({
      brandId: 'BRAND-1',
      outletId: 'OUTLET-1',
      salesChannelId: 'CHANNEL-1',
      orderType: 'PICKUP',
      subtotal: '20.00',
      discountTotal: '0.00',
      grandTotal: '20.00',
      currency: 'SAR',
      appliedOffers: [],
      items: [
        {
          menuItemId: 'ITEM-1',
          quantity: 2,
          modifierIds: [],
          selections: [],
        },
      ],
    });
    const screen = render(<OrderHistoryScreen />);
    await act(async () => {
      fireEvent.press(screen.getByTestId('reorder-order-LQ-COMPLETE'));
    });
    await waitFor(() => {
      expect(mockLoadReorderQuote).toHaveBeenCalledWith('LQ-COMPLETE');
      expect(router.push).toHaveBeenCalledWith('/checkout');
    });
  });

  it('loads every order item and routes the selected item to its rating page', async () => {
    jest
      .mocked(loadOrder)
      .mockResolvedValueOnce(
        completedOrderDetail([
          orderItem('LINE-1', 'ITEM-1', 'Chicken Burger', 'برجر دجاج', 1),
          orderItem('LINE-2', 'ITEM-2', 'French Fries', 'بطاطس مقلية', 2),
        ]),
      );
    const screen = render(<OrderHistoryScreen />);

    fireEvent.press(screen.getByTestId('rate-order-LQ-COMPLETE'));

    expect(screen.getByTestId('rating-picker-card')).toBeTruthy();
    expect(screen.getByTestId('rating-picker-loading')).toBeTruthy();
    expect(await screen.findByText('Chicken Burger')).toBeTruthy();
    expect(screen.getByText('French Fries')).toBeTruthy();
    expect(screen.getByText('Quantity: 2')).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('rating-picker-items').props.contentContainerStyle,
      ),
    ).toMatchObject({ paddingHorizontal: 14, paddingVertical: 18, gap: 16 });
    expect(loadOrder).toHaveBeenCalledWith('LQ-COMPLETE');
    expect(
      screen.getByTestId('rate-item-image-ITEM-2').props.source.uri,
    ).toContain('/fries.webp');

    fireEvent.press(screen.getByTestId('rate-item-ITEM-2'));
    expect(router.push).toHaveBeenCalledWith({
      pathname: '/menu/items/[id]/reviews',
      params: { id: 'ITEM-2', orderId: 'LQ-COMPLETE' },
    });
    expect(screen.queryByTestId('rating-picker-card')).toBeNull();
  });

  it('closes the rating list without navigating', async () => {
    jest
      .mocked(loadOrder)
      .mockResolvedValueOnce(
        completedOrderDetail([
          orderItem('LINE-1', 'ITEM-1', 'Chicken Burger', 'برجر دجاج', 1),
        ]),
      );
    const screen = render(<OrderHistoryScreen />);

    fireEvent.press(screen.getByTestId('rate-order-LQ-COMPLETE'));
    expect(await screen.findByText('Chicken Burger')).toBeTruthy();

    fireEvent.press(screen.getByTestId('rating-picker-close'));
    expect(screen.queryByTestId('rating-picker-card')).toBeNull();
    expect(router.push).not.toHaveBeenCalled();
  });

  it('collapses duplicate lines of the same menu item into one rateable row', async () => {
    jest
      .mocked(loadOrder)
      .mockResolvedValueOnce(
        completedOrderDetail([
          orderItem('LINE-1', 'ITEM-1', 'Chicken Burger', 'برجر دجاج', 1),
          orderItem('LINE-2', 'ITEM-1', 'Chicken Burger', 'برجر دجاج', 2),
        ]),
      );
    const screen = render(<OrderHistoryScreen />);

    fireEvent.press(screen.getByTestId('rate-order-LQ-COMPLETE'));

    expect(await screen.findByText('Chicken Burger')).toBeTruthy();
    expect(screen.getByText('Quantity: 3')).toBeTruthy();
    expect(screen.getAllByTestId('rate-item-ITEM-1')).toHaveLength(1);
  });

  it('uses Arabic order-item names when the app language is Arabic', async () => {
    mockLocale = 'ar';
    jest
      .mocked(loadOrder)
      .mockResolvedValueOnce(
        completedOrderDetail([
          orderItem('LINE-1', 'ITEM-1', 'Chicken Burger', 'برجر دجاج', 2),
        ]),
      );
    const screen = render(<OrderHistoryScreen />);

    fireEvent.press(screen.getByTestId('rate-order-LQ-COMPLETE'));

    expect(await screen.findByText('برجر دجاج')).toBeTruthy();
    expect(screen.getByText('الكمية: 2')).toBeTruthy();
    expect(screen.queryByText('Chicken Burger')).toBeNull();
  });

  it('offers a working retry when order items fail to load', async () => {
    jest
      .mocked(loadOrder)
      .mockRejectedValueOnce(new Error('network'))
      .mockResolvedValueOnce(
        completedOrderDetail([
          orderItem('LINE-1', 'ITEM-1', 'Chicken Burger', 'برجر دجاج', 1),
        ]),
      );
    const screen = render(<OrderHistoryScreen />);

    fireEvent.press(screen.getByTestId('rate-order-LQ-COMPLETE'));
    expect(
      await screen.findByText(
        'The order items could not be loaded from the backend.',
      ),
    ).toBeTruthy();
    fireEvent.press(screen.getByTestId('rating-picker-retry'));

    expect(await screen.findByText('Chicken Burger')).toBeTruthy();
    expect(loadOrder).toHaveBeenCalledTimes(2);
  });

  it('does not load rating items for an order that is not completed', () => {
    const screen = render(<OrderHistoryScreen />);

    fireEvent.press(screen.getByTestId('rate-order-LQ-CURRENT'));

    expect(screen.getByTestId('rating-picker-card')).toBeTruthy();
    expect(screen.getByTestId('rating-picker-blocked')).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('rating-picker-layer').props.style),
    ).toMatchObject({ backgroundColor: 'transparent' });
    expect(
      StyleSheet.flatten(screen.getByTestId('rating-picker-card').props.style),
    ).toMatchObject({ backgroundColor: '#E4EEE8', borderRadius: 36 });
    expect(
      screen.getByText('Only completed orders can be rated.'),
    ).toBeTruthy();
    expect(loadOrder).not.toHaveBeenCalled();
  });

  it('shows the rating sheet immediately and ignores the opening tap on the backdrop', async () => {
    jest
      .mocked(loadOrder)
      .mockResolvedValueOnce(
        completedOrderDetail([
          orderItem('LINE-1', 'ITEM-1', 'Chicken Burger', 'برجر دجاج', 1),
        ]),
      );
    const screen = render(<OrderHistoryScreen />);

    fireEvent.press(screen.getByTestId('rate-order-LQ-COMPLETE'));

    const modal = screen.UNSAFE_getByType(Modal);
    expect(modal.props.visible).toBe(true);
    expect(modal.props.presentationStyle).toBe('overFullScreen');
    expect(modal.props.transparent).toBe(true);
    expect(screen.getByTestId('rating-picker-layer')).toBeTruthy();
    expect(screen.getByTestId('rating-picker-card')).toBeTruthy();
    const backdrop = screen.getByTestId('rating-picker-backdrop', {
      includeHiddenElements: true,
    });
    expect(backdrop.props.pointerEvents).toBe('none');
    fireEvent.press(backdrop);
    expect(screen.getByTestId('rating-picker-card')).toBeTruthy();
    expect(await screen.findByText('Chicken Burger')).toBeTruthy();
  });
});

function orderItem(
  id: string,
  menuItemId: string,
  nameEn: string,
  nameAr: string,
  quantity: number,
) {
  return {
    id,
    menuItemId,
    nameEn,
    nameAr,
    quantity,
    unitPrice: '20.00',
    totalPrice: '20.00',
    status: 'COMPLETED',
    modifiers: [],
  };
}

function completedOrderDetail(
  items: CustomerOrderDetail['items'],
): CustomerOrderDetail {
  return {
    id: 'LQ-COMPLETE',
    brandId: 'BRAND-1',
    outletId: 'OUTLET-1',
    orderType: 'DELIVERY',
    status: 'COMPLETED',
    grandTotal: '35.00',
    currency: 'SAR',
    placedAt: '2024-05-18T10:12:00Z',
    salesChannelId: 'CHANNEL-1',
    subtotal: '35.00',
    discountTotal: '0.00',
    deliveryFee: '0.00',
    taxTotal: '0.00',
    items,
    appliedOffers: [],
  };
}
