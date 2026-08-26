import AsyncStorage from '@react-native-async-storage/async-storage';

const COUNTER_KEY_PREFIX = 'luqma.profile-image-upload-counter.v1.';
const MAX_FILENAME_LENGTH = 255;
const allocationQueues = new Map<string, Promise<unknown>>();

const EXTENSION_BY_CONTENT_TYPE: Readonly<Record<string, string>> = {
  'image/jpeg': 'jpg',
  'image/png': 'png',
  'image/webp': 'webp',
};

function incrementDecimal(value: string | null): string {
  const digits = value?.match(/^\d+$/u) ? value.replace(/^0+(?=\d)/u, '') : '0';
  const result = digits.split('');
  let carry = 1;
  for (let index = result.length - 1; index >= 0 && carry; index -= 1) {
    const next = Number(result[index]) + carry;
    result[index] = String(next % 10);
    carry = next >= 10 ? 1 : 0;
  }
  if (carry) result.unshift('1');
  return result.join('');
}

export function profileImageFilename(
  fullName: string | undefined,
  counter: string,
  contentType: string,
): string {
  const extension = EXTENSION_BY_CONTENT_TYPE[contentType];
  if (!extension) throw new Error('Unsupported profile image content type');
  const safeName = (fullName ?? '')
    .normalize('NFKC')
    .replace(/[^\p{L}\p{N}]+/gu, '_')
    .replace(/^_+|_+$/gu, '') || 'customer';
  const suffix = `_${counter.padStart(2, '0')}.${extension}`;
  const availableNameLength = Math.max(1, MAX_FILENAME_LENGTH - suffix.length);
  return `${safeName.slice(0, availableNameLength).replace(/_+$/u, '') || 'customer'}${suffix}`;
}

/**
 * Reserves the next device-local number for one backend customer. The queue
 * prevents two rapid picker completions from receiving the same filename.
 */
export async function allocateProfileImageFilename(
  customerId: string,
  fullName: string | undefined,
  contentType: string,
): Promise<string> {
  const storageKey = `${COUNTER_KEY_PREFIX}${customerId}`;
  const previous = allocationQueues.get(storageKey) ?? Promise.resolve();
  const allocation = previous.then(async () => {
    const nextCounter = incrementDecimal(await AsyncStorage.getItem(storageKey));
    await AsyncStorage.setItem(storageKey, nextCounter);
    return profileImageFilename(fullName, nextCounter, contentType);
  });
  allocationQueues.set(storageKey, allocation.catch(() => undefined));
  return allocation;
}

export const PROFILE_IMAGE_COUNTER_KEY_PREFIX = COUNTER_KEY_PREFIX;
