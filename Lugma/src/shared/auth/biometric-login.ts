import * as Crypto from 'expo-crypto';
import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';

const KEY = 'luqma.biometric.v1';
type LocalAuth = typeof import('expo-local-authentication');

async function loadLocalAuthentication(): Promise<LocalAuth | null> {
  if (Platform.OS === 'web') return null;
  try {
    // Loaded only when fingerprint is used. A top-level import crashes app boot
    // when the native module is missing from the installed binary.
    return await import('expo-local-authentication');
  } catch {
    return null;
  }
}

export interface BiometricEnrollment {
  deviceId: string;
  secret: string;
}

export interface BiometricAvailability {
  hardware: boolean;
  enrolled: boolean;
  supported: boolean;
}

function isEnrollment(value: unknown): value is BiometricEnrollment {
  if (!value || typeof value !== 'object') return false;
  const enrollment = value as Partial<BiometricEnrollment>;
  return typeof enrollment.deviceId === 'string'
    && enrollment.deviceId.trim().length > 0
    && typeof enrollment.secret === 'string'
    && enrollment.secret.length >= 32;
}

export async function biometricAvailability(): Promise<BiometricAvailability> {
  const localAuth = await loadLocalAuthentication();
  if (!localAuth) {
    return { hardware: false, enrolled: false, supported: false };
  }
  try {
    const hardware = await localAuth.hasHardwareAsync();
    const enrolled = hardware && (await localAuth.isEnrolledAsync());
    return { hardware, enrolled: Boolean(enrolled), supported: Boolean(hardware && enrolled) };
  } catch {
    return { hardware: false, enrolled: false, supported: false };
  }
}

export async function loadBiometricEnrollment(): Promise<BiometricEnrollment | null> {
  try {
    const raw = await SecureStore.getItemAsync(KEY);
    if (!raw) return null;
    const parsed: unknown = JSON.parse(raw);
    return isEnrollment(parsed) ? parsed : null;
  } catch {
    return null;
  }
}

export async function authenticateBiometric(prompt: string): Promise<boolean> {
  const localAuth = await loadLocalAuthentication();
  if (!localAuth) return false;
  try {
    const result = await localAuth.authenticateAsync({
      promptMessage: prompt,
      cancelLabel: 'Cancel',
      disableDeviceFallback: true,
    });
    return result.success === true;
  } catch {
    return false;
  }
}

export async function createBiometricEnrollment(): Promise<BiometricEnrollment> {
  const bytes = await Crypto.getRandomBytesAsync(32);
  const secret = Array.from(bytes, (value) => value.toString(16).padStart(2, '0')).join('');
  return { deviceId: Crypto.randomUUID(), secret };
}

export async function saveBiometricEnrollment(enrollment: BiometricEnrollment): Promise<void> {
  if (!isEnrollment(enrollment)) {
    throw new Error('Cannot persist an invalid biometric enrollment');
  }
  await SecureStore.setItemAsync(KEY, JSON.stringify(enrollment), {
    keychainAccessible: SecureStore.WHEN_UNLOCKED_THIS_DEVICE_ONLY,
  });
}

export async function clearBiometricEnrollment(): Promise<void> {
  await SecureStore.deleteItemAsync(KEY);
}

export function biometricPlatform(): 'ANDROID' | 'IOS' | 'WEB' | 'UNKNOWN' {
  if (Platform.OS === 'android') return 'ANDROID';
  if (Platform.OS === 'ios') return 'IOS';
  if (Platform.OS === 'web') return 'WEB';
  return 'UNKNOWN';
}
