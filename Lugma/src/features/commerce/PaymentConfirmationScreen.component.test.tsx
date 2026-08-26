import { describe, expect, it } from '@jest/globals';
import { PaymentConfirmationScreen } from './PaymentConfirmationScreen';

describe('PaymentConfirmationScreen', () => {
  it('keeps the legacy deep-link component available', () => {
    expect(PaymentConfirmationScreen).toBeDefined();
  });
});
