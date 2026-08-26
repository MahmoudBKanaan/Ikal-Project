import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { router } from 'expo-router';
import { StyleSheet } from 'react-native';
import { PaymentResultScreen, paymentState } from './PaymentResultScreen';

const mockRefetch = jest.fn();
const mockOpenReceipt = jest.fn();
let mockLocale: 'ar' | 'en' = 'ar';
let mockPayment: Record<string, unknown> | undefined;
let mockPaymentError = false;
let mockReceiptPending = false;

jest.mock('expo-router', () => ({
  router: { push: jest.fn(), replace: jest.fn() },
  useLocalSearchParams: () => ({ id: 'LQ-532901' }),
}));
jest.mock('./use-order-receipt', () => ({
  useOrderReceipt: () => ({
    eligible: true,
    pending: mockReceiptPending,
    error: null,
    receipt: undefined,
    open: mockOpenReceipt,
    retry: mockOpenReceipt,
  }),
}));
jest.mock('./use-support-complaint', () => {
  const openSupport = jest.fn();
  return {
    useSupportComplaint: () => ({ openSupport, supportHost: null }),
    __openSupport: openSupport,
  };
});
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('@tanstack/react-query', () => ({
  useQuery: ({ queryKey }: { queryKey: string[] }) =>
    queryKey[2] === 'order'
      ? {
          data: {
            id: 'LQ-532901',
            status: 'PLACED',
            grandTotal: '104.60',
            currency: 'SAR',
          },
          isError: false,
        }
      : {
          data: mockPayment,
          isError: mockPaymentError,
          refetch: mockRefetch,
        },
}));

describe('PaymentResultScreen', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockLocale = 'ar';
    mockPaymentError = false;
    mockReceiptPending = false;
    mockPayment = {
      id: 'payment-id',
      orderId: 'LQ-532901',
      status: 'CAPTURED',
      providerReference: 'PM-458210',
      amount: '104.60',
      currency: 'SAR',
      paymentMethod: 'MADA',
    };
  });

  it('matches the Arabic reference order and displays backend payment facts', () => {
    const screen = render(<PaymentResultScreen />);

    expect(screen.getByText('إتمام عملية الدفع')).toBeTruthy();
    expect(screen.getByText('تمت عملية الدفع بنجاح')).toBeTruthy();
    expect(screen.getByText('LQ-532901')).toBeTruthy();
    expect(screen.getByText('PM-458210')).toBeTruthy();
    expect(screen.getByText('104.60 SAR')).toBeTruthy();
    expect(
      screen.getByTestId('payment-status-succeeded').props.accessibilityState,
    ).toMatchObject({ selected: true });
    expect(
      screen
        .getByTestId('payment-status-tabs')
        .props.children.map(
          (child: { props: { testID: string } }) => child.props.testID,
        ),
    ).toEqual([
      'payment-status-cancelled',
      'payment-status-failed',
      'payment-status-succeeded',
      'payment-status-pending',
    ]);
    expect(
      StyleSheet.flatten(
        screen.getByTestId('payment-result-header').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row' });
  });

  it('does not infer success when the backend payment request fails', () => {
    mockPayment = undefined;
    mockPaymentError = true;
    const screen = render(<PaymentResultScreen />);

    expect(screen.getByText('جاري التحقق من عملية الدفع')).toBeTruthy();
    expect(screen.queryByText('تمت عملية الدفع بنجاح')).toBeNull();
    fireEvent.press(screen.getByText('إعادة المحاولة'));
    expect(mockRefetch).toHaveBeenCalledTimes(1);
  });

  it('opens the backend-owned receipt, support, and tracking actions', () => {
    const screen = render(<PaymentResultScreen />);

    fireEvent.press(screen.getByTestId('view-payment-receipt'));
    expect(mockOpenReceipt).toHaveBeenCalledTimes(1);
    expect(router.replace).not.toHaveBeenCalledWith('/orders/LQ-532901');
    fireEvent.press(screen.getByTestId('contact-payment-support'));
    expect(router.push).not.toHaveBeenCalledWith('/support');
    expect(
      jest.requireMock<{ __openSupport: { mock: { calls: unknown[][] } } }>(
        './use-support-complaint',
      ).__openSupport,
    ).toHaveBeenCalledWith({ orderId: 'LQ-532901' });
    fireEvent.press(screen.getByTestId('continue-to-order'));
    expect(router.replace).toHaveBeenLastCalledWith('/orders/LQ-532901/track');
  });

  it('returns from payment completion to home without reopening checkout', () => {
    const screen = render(<PaymentResultScreen />);
    fireEvent.press(screen.getByTestId('payment-result-return'));
    expect(router.replace).toHaveBeenCalledWith('/home');
  });
});

describe('paymentState', () => {
  it('maps the backend lifecycle without treating authorization as success', () => {
    expect(paymentState('INITIATED')).toBe('PENDING');
    expect(paymentState('AUTHORIZED')).toBe('PENDING');
    expect(paymentState('CAPTURED')).toBe('SUCCEEDED');
    expect(paymentState('FAILED')).toBe('FAILED');
    expect(paymentState('CANCELLED')).toBe('CANCELLED');
    expect(paymentState('REFUNDED')).toBe('SUCCEEDED');
  });
});
