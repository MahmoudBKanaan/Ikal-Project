import { beforeEach, describe, expect, it, vi } from 'vitest';
import * as Crypto from 'expo-crypto';
import { createIdempotencyKey } from './idempotency';

vi.mock('expo-crypto', () => ({
  randomUUID: vi.fn(),
}));

describe('createIdempotencyKey', () => {
  beforeEach(() => {
    vi.mocked(Crypto.randomUUID).mockReturnValue(
      '123e4567-e89b-42d3-a456-426614174000',
    );
  });

  it('uses the Expo native crypto implementation', () => {
    expect(createIdempotencyKey()).toBe('123e4567-e89b-42d3-a456-426614174000');
    expect(Crypto.randomUUID).toHaveBeenCalledTimes(1);
  });

  it('preserves the mobile order-attempt prefix', () => {
    expect(createIdempotencyKey('MOBILE')).toBe(
      'MOBILE-123e4567-e89b-42d3-a456-426614174000',
    );
  });
});
