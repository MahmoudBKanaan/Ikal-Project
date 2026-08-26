import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { router } from 'expo-router';
import { Linking, StyleSheet } from 'react-native';
import { ApiError } from '@/shared/api/errors';
import {
  addressMarqueeOffsets,
  orderLoadErrorMessage,
  OrderDetailScreen,
  branchGoogleMapsUrl,
  receiptErrorMessage,
} from './OrderDetailScreen';

describe('orderLoadErrorMessage', () => {
  it('does not misreport backend failures as ownership failures', () => {
    expect(
      orderLoadErrorMessage(
        new ApiError('SERVER', 'Internal error', 500),
        true,
      ),
    ).toBe('تعذر تحميل الطلب بسبب مشكلة تقنية. حاول مرة أخرى.');
    expect(
      orderLoadErrorMessage(
        new ApiError('BACKEND_UNAVAILABLE', 'Unavailable'),
        false,
      ),
    ).toBe(
      'The order could not be loaded because of a technical problem. Try again.',
    );
  });

  it('reserves account wording for authentication and access responses', () => {
    expect(
      orderLoadErrorMessage(
        new ApiError('UNAUTHORIZED', 'Authentication required', 401),
        false,
      ),
    ).toBe('Your sign-in session expired. Sign in again.');
    expect(
      orderLoadErrorMessage(new ApiError('NOT_FOUND', 'Missing', 404), true),
    ).toBe('هذا الطلب غير متاح لهذا الحساب.');
  });
});

const mockCancel = jest.fn();
const mockReorder = jest.fn();
const mockReplaceCart = jest.fn();
const mockSelectOutlet = jest.fn();
const mockOpenReceipt = jest.fn();
const mockCancelStoragePrompt = jest.fn();
const mockConfirmStoragePrompt = jest.fn();
const mockCanGoBack = jest.fn(() => true);
let mockParams = { id: 'LQ-532901', created: undefined as string | undefined };
let mockLocale: 'ar' | 'en' = 'en';
let mockPayment: { paymentMethod: string; maskedPan?: string } | undefined;
let mockOrderStatus = 'PLACED';
let mockReceiptSaved = false;
let mockReceiptError: Error | null = null;
let mockStoragePromptOpen = false;
const mockOpenBranchLocation = jest
  .spyOn(Linking, 'openURL')
  .mockResolvedValue(undefined as never);
const order = {
  id: 'LQ-532901',
  status: 'PLACED',
  orderType: 'DELIVERY',
  outletId: 'outlet-1',
  outletNameEn: 'Luqma Abha',
  outletNameAr: 'لقمة أبها',
  outletLatitude: '18.260934',
  outletLongitude: '42.617525',
  customerNote: 'Home: Abha',
  placedAt: '2024-05-18T10:12:00Z',
  subtotal: '100.00',
  discountTotal: '10.00',
  deliveryFee: '15.00',
  taxTotal: '15.75',
  taxRate: '0.15',
  grandTotal: '120.75',
  currency: 'SAR',
  items: [
    {
      id: 'line-1',
      menuItemId: 'item',
      nameEn: 'Grilled chicken wrap',
      nameAr: 'راب دجاج مشوي',
      quantity: 1,
      totalPrice: '35.00',
      specifications: [
        {
          id: 'specification-snapshot-1',
          specificationId: 'size',
          optionId: 'big',
          specificationNameEn: 'Size',
          specificationNameAr: 'الحجم',
          optionNameEn: 'Big',
          optionNameAr: 'كبير',
          priceDelta: '2.0000',
        },
      ],
    },
  ],
  appliedOffers: [
    {
      id: 'offer-1',
      code: 'LUQMA_MEAL_28',
      titleEn: 'Luqma meal offer',
      titleAr: 'عرض وجبة لقمة',
      discountAmount: '10.00',
      explanationEn: 'Applied Luqma meal offer for a 10.0000 discount',
      explanationAr: 'تم تطبيق عرض وجبة لقمة بخصم 10.0000',
    },
  ],
};

jest.mock('expo-router', () => ({
  router: {
    back: jest.fn(),
    push: jest.fn(),
    replace: jest.fn(),
    canGoBack: () => mockCanGoBack(),
  },
  useLocalSearchParams: () => mockParams,
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('./use-order-receipt', () => ({
  useOrderReceipt: (_orderId?: string, status?: string) => ({
    eligible: status === 'COMPLETED',
    pending: false,
    saved: mockReceiptSaved,
    error: mockReceiptError,
    storagePromptOpen: mockStoragePromptOpen,
    receipt:
      status === 'COMPLETED'
        ? {
            invoiceNumber: 'SIM-SINV-2026-000001',
            issuedAt: '2026-08-18T12:00:00Z',
          }
        : undefined,
    open: mockOpenReceipt,
    cancelStoragePrompt: mockCancelStoragePrompt,
    confirmStoragePrompt: mockConfirmStoragePrompt,
    retry: mockOpenReceipt,
  }),
}));
jest.mock('@/features/catalog/use-catalog', () => ({
  useCatalog: () => ({ data: { items: [] } }),
}));
jest.mock('@/features/catalog/use-outlets', () => ({
  useOutlets: () => ({
    data: [
      {
        id: 'outlet-1',
        nameEn: 'Luqma Abha',
        nameAr: 'لقمة أبها',
        displayName: 'لقمة أبها',
      },
    ],
  }),
}));
jest.mock('@/features/cart/store', () => ({
  useCartStore: (
    selector: (state: { replace: typeof mockReplaceCart }) => unknown,
  ) => selector({ replace: mockReplaceCart }),
}));
jest.mock('@/features/catalog/store', () => ({
  useCatalogContext: (
    selector: (state: { selectOutlet: typeof mockSelectOutlet }) => unknown,
  ) => selector({ selectOutlet: mockSelectOutlet }),
}));
jest.mock('@tanstack/react-query', () => ({
  useQuery: ({ queryKey }: { queryKey: string[] }) =>
    queryKey[2] === 'order'
      ? {
          data: { ...order, status: mockOrderStatus },
          isLoading: false,
          isError: false,
        }
      : { data: mockPayment },
  useMutation: (options: {
    mutationKey?: string[];
    onSuccess?: (value: unknown) => void;
  }) => {
    if (options.mutationKey?.includes('reorder')) {
      return {
        mutate: () => {
          mockReorder();
          options.onSuccess?.({
            outletId: 'outlet-1',
            orderType: 'DELIVERY',
            customerNote: 'Home: Abha',
            items: [
              {
                menuItemId: 'item',
                quantity: 2,
                modifierIds: ['modifier'],
                selections: [],
              },
            ],
          });
        },
        isPending: false,
        isError: false,
      };
    }
    return { mutate: mockCancel, isPending: false, isError: false };
  },
  useQueryClient: () => ({ invalidateQueries: jest.fn() }),
}));

describe('OrderDetailScreen', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockCanGoBack.mockReturnValue(true);
    mockParams = { id: 'LQ-532901', created: undefined };
    mockLocale = 'en';
    mockPayment = undefined;
    mockOrderStatus = 'PLACED';
    mockReceiptSaved = false;
    mockReceiptError = null;
    mockStoragePromptOpen = false;
    mockOpenBranchLocation.mockResolvedValue(undefined as never);
  });

  it('renders server totals and sends cancellation only after confirmation', () => {
    const screen = render(<OrderDetailScreen />);
    expect(screen.getByText('Luqma Abha')).toBeTruthy();
    expect(
      screen.getByText(
        /Grilled chicken wrap\s+Size: Big \(\+2\.0000 SAR\)/,
      ),
    ).toBeTruthy();
    expect(screen.getByText('120.75 SAR')).toBeTruthy();
    expect(screen.getByText('VAT 15%')).toBeTruthy();
    expect(screen.getByText('15.75 SAR')).toBeTruthy();
    expect(screen.getByText('Luqma meal offer')).toBeTruthy();
    expect(screen.getByTestId('order-detail-offer-offer-1')).toBeTruthy();
    expect(screen.getByTestId('order-detail-discount-row')).toBeTruthy();
    expect(screen.getByText(/Payment details are not published/)).toBeTruthy();
    expect(screen.getByTestId('order-detail-card-t')).toBeTruthy();
    expect(screen.getByTestId('order-detail-date-card')).toBeTruthy();
    expect(screen.getByTestId('order-detail-type-card')).toBeTruthy();
    expect(screen.getByTestId('order-detail-location-card')).toBeTruthy();
    expect(screen.getByText('Branch Location')).toBeTruthy();
    expect(screen.getByTestId('order-detail-branch-location-icon')).toHaveStyle(
      {
        tintColor: '#FF6554',
      },
    );
    fireEvent.press(screen.getByTestId('order-detail-branch-location-link'));
    expect(mockOpenBranchLocation).toHaveBeenCalledWith(
      'https://www.google.com/maps/search/?api=1&query=18.260934,42.617525',
    );
    expect(screen.getByTestId('order-detail-payment-card')).toBeTruthy();
    expect(screen.getByTestId('order-detail-address-card')).toBeTruthy();
    expect(screen.queryByTestId('order-detail-branch-row')).toBeNull();
    expect(screen.queryByTestId('order-detail-payment-row')).toBeNull();
    fireEvent.press(screen.getByTestId('cancel-order'));
    expect(mockCancel).not.toHaveBeenCalled();
    expect(screen.getByTestId('cancel-order-confirmation-card')).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('cancel-order-confirmation-card').props.style,
      ),
    ).toMatchObject({
      maxWidth: 410,
      paddingHorizontal: 24,
      paddingTop: 26,
      paddingBottom: 22,
      borderRadius: 34,
      backgroundColor: '#E5F0EA',
      elevation: 14,
    });
    expect(screen.getByText('Cancel this order?')).toHaveStyle({
      color: '#FF6554',
      fontSize: 30,
    });
    expect(
      screen.getByText('Your order will not be cancelled unless you confirm.'),
    ).toHaveStyle({ color: '#08764F', fontSize: 19, lineHeight: 28 });
    expect(screen.getByTestId('cancel-order-keep')).toHaveStyle({
      minHeight: 54,
      borderRadius: 27,
      backgroundColor: '#08764F',
    });
    expect(screen.getByText('Cancel this order?')).toBeTruthy();
    fireEvent.press(screen.getByTestId('cancel-order-confirm'));
    expect(mockCancel).toHaveBeenCalledTimes(1);
    expect(screen.queryByTestId('cancel-order-confirmation-card')).toBeNull();
  });

  it('opens the specific item page when its order-summary image is pressed in English', () => {
    const screen = render(<OrderDetailScreen />);

    const itemImage = screen.getByTestId('order-detail-item-image-item');
    expect(itemImage.props.accessibilityLabel).toBe(
      'View Grilled chicken wrap',
    );

    fireEvent.press(itemImage);

    expect(router.push).toHaveBeenCalledWith('/menu/items/item');
  });

  it('builds only valid Google Maps branch links', () => {
    expect(branchGoogleMapsUrl('18.260934', '42.617525')).toBe(
      'https://www.google.com/maps/search/?api=1&query=18.260934,42.617525',
    );
    expect(branchGoogleMapsUrl(null, '42.617525')).toBeNull();
    expect(branchGoogleMapsUrl('91', '42.617525')).toBeNull();
  });

  it('dismisses cancellation from the backdrop or keep-order action without cancelling', () => {
    const screen = render(<OrderDetailScreen />);

    fireEvent.press(screen.getByTestId('cancel-order'));
    fireEvent.press(
      screen.getByTestId('cancel-order-confirmation-backdrop', {
        includeHiddenElements: true,
      }),
    );
    expect(mockCancel).not.toHaveBeenCalled();
    expect(screen.queryByTestId('cancel-order-confirmation-card')).toBeNull();

    fireEvent.press(screen.getByTestId('cancel-order'));
    fireEvent.press(screen.getByTestId('cancel-order-keep'));
    expect(mockCancel).not.toHaveBeenCalled();
    expect(screen.queryByTestId('cancel-order-confirmation-card')).toBeNull();
  });

  it('returns through history, or the orders list when history is empty', () => {
    const screen = render(<OrderDetailScreen />);
    fireEvent.press(screen.getByTestId('order-detail-return'));
    expect(router.back).toHaveBeenCalledTimes(1);
    expect(router.replace).not.toHaveBeenCalled();

    mockCanGoBack.mockReturnValue(false);
    fireEvent.press(screen.getByTestId('order-detail-return'));
    expect(router.replace).toHaveBeenCalledWith('/orders');
  });

  it('leaves a just-created order to home instead of the empty checkout cart', () => {
    mockParams = { id: 'LQ-532901', created: 'true' };
    const screen = render(<OrderDetailScreen />);
    fireEvent.press(screen.getByTestId('order-detail-return'));
    expect(router.replace).toHaveBeenCalledWith('/home');
    expect(router.back).not.toHaveBeenCalled();
  });

  it('loads a server-validated reorder into a fresh cart and opens checkout', () => {
    const screen = render(<OrderDetailScreen />);
    fireEvent.press(screen.getByTestId('reorder-order'));
    expect(mockReorder).toHaveBeenCalledTimes(1);
    expect(mockSelectOutlet).toHaveBeenCalledWith('outlet-1');
    expect(mockReplaceCart).toHaveBeenCalledWith(
      'outlet-1',
      'MOBILE_DELIVERY',
      [
        expect.objectContaining({
          menuItemId: 'item',
          quantity: 2,
          modifierIds: ['modifier'],
        }),
      ],
      'Home: Abha',
    );
    expect(router.push).toHaveBeenCalledWith('/checkout');
  });

  it('explains why incomplete orders cannot download a receipt', () => {
    const processing = render(<OrderDetailScreen />);
    expect(
      processing.getByTestId('download-receipt').props.accessibilityState,
    ).toMatchObject({ disabled: false });
    fireEvent.press(processing.getByTestId('download-receipt'));
    expect(mockOpenReceipt).not.toHaveBeenCalled();
    expect(processing.getByTestId('auth-notice-card')).toBeTruthy();
    expect(
      processing.getByText(
        "You can't download a receipt for incompleted orders.",
      ),
    ).toBeTruthy();
    expect(processing.getByText('Receipt unavailable')).toBeTruthy();
    fireEvent.press(processing.getByTestId('auth-notice-close'));
    expect(processing.queryByTestId('auth-notice-card')).toBeNull();
    processing.unmount();

    mockOrderStatus = 'COMPLETED';
    const completed = render(<OrderDetailScreen />);
    expect(
      completed.getByTestId('download-receipt').props.accessibilityState,
    ).toMatchObject({ disabled: false });
    fireEvent.press(completed.getByTestId('download-receipt'));
    expect(mockOpenReceipt).toHaveBeenCalledTimes(1);
    expect(completed.getByText('Download receipt')).toBeTruthy();
    expect(completed.getByTestId('order-detail-invoice-row')).toBeTruthy();
    expect(completed.getByText(/SIM-SINV-2026-000001/)).toBeTruthy();
  });

  it('confirms when the receipt has been saved to a download folder', () => {
    mockReceiptSaved = true;
    const screen = render(<OrderDetailScreen />);
    expect(screen.getByTestId('download-receipt-saved')).toBeTruthy();
    expect(
      screen.getByText('The receipt was saved to your download folder.'),
    ).toBeTruthy();
  });

  it('shows a Lugma-themed storage explanation before requesting access', () => {
    mockStoragePromptOpen = true;
    const screen = render(<OrderDetailScreen />);

    expect(screen.getByTestId('receipt-storage-prompt')).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('receipt-storage-prompt').props.style,
      ),
    ).toMatchObject({ backgroundColor: 'transparent' });
    expect(
      screen.getByText(
        'This device needs your approval to save the receipt in Downloads. Luqma will not access your other files.',
      ),
    ).toBeTruthy();
    fireEvent.press(screen.getByTestId('receipt-storage-confirm'));
    expect(mockConfirmStoragePrompt).toHaveBeenCalledTimes(1);
  });

  it('shows a receipt failure next to the download action', () => {
    mockReceiptError = new ApiError(
      'SERVER',
      'The tax invoice could not be stored.',
      500,
    );
    const screen = render(<OrderDetailScreen />);
    expect(screen.getByTestId('download-receipt-error')).toBeTruthy();
    expect(
      screen.getByText('The tax invoice could not be stored.'),
    ).toBeTruthy();
    expect(receiptErrorMessage(mockReceiptError, false)).toBe(
      'The tax invoice could not be stored.',
    );
  });

  it('stacks each compact order action above a contained, wrapping label', () => {
    const screen = render(<OrderDetailScreen />);

    [
      screen.getByTestId('reorder-order'),
      screen.getByTestId('contact-order-support'),
      screen.getByTestId('download-receipt'),
    ].forEach((action) => {
      expect(StyleSheet.flatten(action?.props.style)).toMatchObject({
        flexDirection: 'column',
        minHeight: 116,
        minWidth: 0,
      });
    });

    ['Reorder', 'Contact support', 'Download receipt'].forEach((label) => {
      expect(
        StyleSheet.flatten(screen.getByText(label).props.style),
      ).toMatchObject({
        width: '100%',
        flexShrink: 1,
        textAlign: 'center',
      });
    });
  });

  it('reverses every affected English horizontal group without changing nested columns', () => {
    mockLocale = 'en';
    const screen = render(<OrderDetailScreen />);

    [
      'order-detail-header',
      'order-detail-id-row',
      'order-detail-status-row',
      'order-detail-branch-location-row',
      'order-detail-split',
      'order-detail-timeline-PLACED',
      'order-detail-item-line-1',
      'order-detail-price-line-1',
      'order-detail-quantity-line-1',
      'order-detail-subtotal-row',
      'order-detail-total-row',
      'order-detail-actions',
    ].forEach((testID) => {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        direction: 'ltr',
        flexDirection: 'row-reverse',
      });
    });

    expect(
      StyleSheet.flatten(screen.getByTestId('reorder-order').props.style),
    ).toMatchObject({ flexDirection: 'column' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-detail-return-icon').props.style,
      ),
    ).toMatchObject({
      width: 54,
      height: 54,
      transform: [{ scaleX: -1 }],
    });

    fireEvent.press(screen.getByTestId('cancel-order'));
    expect(
      StyleSheet.flatten(
        screen.getByTestId('cancel-order-confirmation-actions').props.style,
      ),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
  });

  it('keeps every Arabic detail row in the designed physical order', () => {
    mockLocale = 'ar';
    mockPayment = { paymentMethod: 'CASH' };
    const screen = render(<OrderDetailScreen />);

    [
      'order-detail-header',
      'order-detail-id-row',
      'order-detail-status-row',
      'order-detail-split',
      'order-detail-timeline-PLACED',
      'order-detail-item-line-1',
      'order-detail-price-line-1',
      'order-detail-quantity-line-1',
      'order-detail-subtotal-row',
      'order-detail-total-row',
      'order-detail-actions',
    ].forEach((testID) => {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        direction: 'ltr',
        flexDirection: 'row',
      });
    });

    expect(screen.getByText('لقمة أبها')).toBeTruthy();
    expect(screen.getByText('موقع الفرع')).toBeTruthy();
    expect(screen.queryByText('outlet-1')).toBeNull();
    expect(screen.queryByText(/معرف الفرع المؤكد من الخادم/)).toBeNull();
    expect(screen.getAllByText('إعادة الطلب')[0]).toBeTruthy();
    expect(screen.getByText('التواصل مع الدعم')).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-detail-return-icon').props.style,
      ),
    ).toMatchObject({ width: 54, height: 54 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-detail-return-icon').props.style,
      ).transform,
    ).toBeUndefined();
    fireEvent.press(screen.getByTestId('cancel-order'));
    expect(screen.getByText('هل تريد إلغاء الطلب؟')).toBeTruthy();
    expect(screen.getByText('تأكيد الإلغاء')).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('cancel-order-confirmation-actions').props.style,
      ),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row',
    });
    expect(mockCancel).not.toHaveBeenCalled();
    expect(
      screen.getByTestId('order-detail-payment-card-value').props.children,
    ).toBe('نقداً');
    expect(screen.queryByTestId('order-detail-branch-title')).toBeNull();
    expect(screen.queryByTestId('order-detail-payment-title')).toBeNull();
    [
      'order-detail-date-card-value',
      'order-detail-type-card-value',
      'order-detail-location-card-value',
      'order-detail-payment-card-value',
    ].forEach((testID) => {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({ textAlign: 'right' });
    });
    [
      'order-detail-id-row-value',
      'order-detail-status-row-value',
      'order-detail-subtotal-row-value',
      'order-detail-total-row-value',
    ].forEach((testID) => {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({ textAlign: 'right' });
    });
    expect(
      StyleSheet.flatten(screen.getAllByText('تم إنشاء الطلب')[1]!.props.style),
    ).toMatchObject({ textAlign: 'center' });
    expect(
      StyleSheet.flatten(screen.getAllByText('إعادة الطلب')[0]!.props.style),
    ).toMatchObject({ textAlign: 'center' });
  });

  it('shows only the recorded Mada method for a Mada order', () => {
    mockLocale = 'ar';
    mockPayment = { paymentMethod: 'MADA', maskedPan: '•••• 4242' };
    const screen = render(<OrderDetailScreen />);

    expect(screen.getByTestId('order-detail-payment-card')).toBeTruthy();
    expect(screen.queryByTestId('order-detail-payment-method-icon')).toBeNull();
    expect(screen.getByText(/مدى/)).toBeTruthy();
    expect(screen.queryByText('نقداً')).toBeNull();
  });

  it('keeps the English address on one line and loops it from right to left', () => {
    mockLocale = 'en';
    const screen = render(<OrderDetailScreen />);
    const viewport = screen.getByTestId('order-detail-address-card-value');
    const measure = screen.getByTestId(
      'order-detail-address-card-value-measure',
    );

    expect(measure.props.numberOfLines).toBe(1);
    expect(viewport.props.accessibilityHint).toBe(
      'Address scrolls continuously from right to left',
    );
    expect(addressMarqueeOffsets(240, false)).toEqual({ start: 0, end: -240 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('order-detail-address-card').props.style,
      ),
    ).toMatchObject({ minHeight: 52 });
  });

  it('keeps the Arabic address on one line and loops it from left to right', () => {
    mockLocale = 'ar';
    const screen = render(<OrderDetailScreen />);
    const viewport = screen.getByTestId('order-detail-address-card-value');
    const measure = screen.getByTestId(
      'order-detail-address-card-value-measure',
    );

    expect(measure.props.numberOfLines).toBe(1);
    expect(viewport.props.accessibilityHint).toBe(
      'يتحرك العنوان باستمرار من اليسار إلى اليمين',
    );
    expect(addressMarqueeOffsets(240, true)).toEqual({ start: -240, end: 0 });
  });
});
