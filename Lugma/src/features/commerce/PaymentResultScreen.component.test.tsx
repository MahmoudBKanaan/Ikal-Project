import { describe, expect, it, jest } from '@jest/globals';
import { render } from '@testing-library/react-native';
import { PaymentResultScreen } from './PaymentResultScreen';

jest.mock('expo-router', () => ({
  router: { push: jest.fn(), replace: jest.fn() },
  useLocalSearchParams: () => ({ id: 'LQ-532901' }),
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
jest.mock('@tanstack/react-query', () => ({
  useQuery: ({ queryKey }: { queryKey: string[] }) => queryKey[2] === 'order'
    ? { data: { id: 'LQ-532901', status: 'PLACED', grandTotal: '104.60', currency: 'SAR' }, isLoading: false }
    : { data: undefined, isError: true },
}));

describe('PaymentResultScreen', () => {
  it('shows backend order facts and does not infer a missing payment result', () => {
    const screen = render(<PaymentResultScreen />);
    expect(screen.getByText('LQ-532901')).toBeTruthy();
    expect(screen.getByText('104.60 SAR')).toBeTruthy();
    expect(screen.getByText(/does not publish a customer payment-status endpoint/)).toBeTruthy();
  });
});
