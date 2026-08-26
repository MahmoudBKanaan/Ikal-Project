import { CheckoutScreen } from './CheckoutScreen';

/**
 * Backward-compatible deep-link target for builds that still reference
 * `/checkout/payment`. Checkout is now one server-quoted completion flow.
 */
export function PaymentConfirmationScreen() {
  return <CheckoutScreen />;
}
