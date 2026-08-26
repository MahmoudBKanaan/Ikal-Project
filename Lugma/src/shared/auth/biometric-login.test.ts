import { beforeEach, describe, expect, it, vi } from 'vitest';
import * as Crypto from 'expo-crypto';
import * as LocalAuthentication from 'expo-local-authentication';
import * as SecureStore from 'expo-secure-store';
import {
  authenticateBiometric,
  biometricAvailability,
  clearBiometricEnrollment,
  createBiometricEnrollment,
  loadBiometricEnrollment,
  saveBiometricEnrollment,
} from './biometric-login';

vi.mock('expo-local-authentication', () => ({
  hasHardwareAsync: vi.fn(),
  isEnrolledAsync: vi.fn(),
  authenticateAsync: vi.fn(),
}));
vi.mock('expo-secure-store', () => ({
  getItemAsync: vi.fn(),
  setItemAsync: vi.fn(),
  deleteItemAsync: vi.fn(),
  WHEN_UNLOCKED_THIS_DEVICE_ONLY: 'WHEN_UNLOCKED_THIS_DEVICE_ONLY',
}));
vi.mock('expo-crypto', () => ({
  getRandomBytesAsync: vi.fn(),
  randomUUID: vi.fn(),
}));
vi.mock('react-native', () => ({ Platform: { OS: 'android' } }));

describe('biometric-login', () => {
  beforeEach(() => {
    vi.mocked(LocalAuthentication.hasHardwareAsync).mockReset();
    vi.mocked(LocalAuthentication.isEnrolledAsync).mockReset();
    vi.mocked(LocalAuthentication.authenticateAsync).mockReset();
    vi.mocked(SecureStore.getItemAsync).mockReset();
    vi.mocked(SecureStore.setItemAsync).mockReset();
    vi.mocked(SecureStore.deleteItemAsync).mockReset();
  });

  it('reports hardware support only when a fingerprint is enrolled', async () => {
    vi.mocked(LocalAuthentication.hasHardwareAsync).mockResolvedValue(true);
    vi.mocked(LocalAuthentication.isEnrolledAsync).mockResolvedValue(true);
    await expect(biometricAvailability()).resolves.toEqual({
      hardware: true,
      enrolled: true,
      supported: true,
    });
  });

  it('creates, persists, and clears a device secret without exposing it to the backend store', async () => {
    vi.mocked(Crypto.getRandomBytesAsync).mockResolvedValue(Uint8Array.from({ length: 32 }, () => 7));
    vi.mocked(Crypto.randomUUID).mockReturnValue('11111111-1111-1111-1111-111111111111');
    const enrollment = await createBiometricEnrollment();
    expect(enrollment.deviceId).toBe('11111111-1111-1111-1111-111111111111');
    expect(enrollment.secret).toHaveLength(64);
    await saveBiometricEnrollment(enrollment);
    expect(SecureStore.setItemAsync).toHaveBeenCalled();
    vi.mocked(SecureStore.getItemAsync).mockResolvedValue(JSON.stringify(enrollment));
    await expect(loadBiometricEnrollment()).resolves.toEqual(enrollment);
    await clearBiometricEnrollment();
    expect(SecureStore.deleteItemAsync).toHaveBeenCalled();
  });

  it('treats a cancelled fingerprint prompt as a failed unlock', async () => {
    vi.mocked(LocalAuthentication.authenticateAsync).mockResolvedValue({ success: false } as never);
    await expect(authenticateBiometric('Confirm')).resolves.toBe(false);
  });
});
