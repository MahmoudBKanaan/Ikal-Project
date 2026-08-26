import * as Crypto from 'expo-crypto';

/**
 * Creates a native-safe idempotency key.
 *
 * React Native's Hermes runtime does not expose the browser `crypto` global,
 * so request IDs must use Expo's cross-platform crypto module.
 */
export function createIdempotencyKey(prefix?: string): string {
  const uuid = Crypto.randomUUID();
  return prefix ? `${prefix}-${uuid}` : uuid;
}
