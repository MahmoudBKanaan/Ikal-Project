import { Platform } from 'react-native';
import Constants from 'expo-constants';

import {
  inferBackendUrlFromHostUri,
  isLoopbackApiUrl,
  normalizeApiUrl,
} from './api-url';

const configured =
  process.env.EXPO_PUBLIC_API_URL ?? Constants.expoConfig?.extra?.apiUrl;
const configuredByEnv =
  typeof process.env.EXPO_PUBLIC_API_URL === 'string' &&
  process.env.EXPO_PUBLIC_API_URL.trim().length > 0;
const normalizedConfiguredApiUrl = normalizeApiUrl(configured);
const hostUri = Constants.expoConfig?.hostUri;

function resolveApiUrl(): string {
  if (configuredByEnv || Platform.OS !== 'android' || !__DEV__)
    return normalizedConfiguredApiUrl;
  const fallbackFromHostUri = inferBackendUrlFromHostUri(hostUri);
  if (isLoopbackApiUrl(normalizedConfiguredApiUrl) && fallbackFromHostUri)
    return fallbackFromHostUri;
  return normalizedConfiguredApiUrl;
}

export const runtime = Object.freeze({
  apiUrl: resolveApiUrl(),
  brandCode: String(Constants.expoConfig?.extra?.brandCode ?? 'LUQMA'),
  salesChannelCode: String(
    Constants.expoConfig?.extra?.salesChannelCode ?? 'IKAL_APP',
  ),
  requestTimeoutMs: 15_000,
});
