import { describe, expect, it } from 'vitest';
import { resolveNetworkState } from './network-state';

describe('resolveNetworkState', () => {
  it('treats either explicit disconnection signal as offline', () => {
    expect(
      resolveNetworkState({
        isConnected: false,
        isInternetReachable: null,
      }),
    ).toBe(false);
    expect(
      resolveNetworkState({
        isConnected: true,
        isInternetReachable: false,
      }),
    ).toBe(false);
  });

  it('accepts an affirmative signal when neither signal is negative', () => {
    expect(
      resolveNetworkState({
        isConnected: true,
        isInternetReachable: null,
      }),
    ).toBe(true);
  });

  it('does not invent a connection state before NetInfo knows it', () => {
    expect(
      resolveNetworkState({
        isConnected: null,
        isInternetReachable: null,
      }),
    ).toBeNull();
  });
});
