import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';
import NativePasswordManager, {
  type NativePasswordCredential,
  type NativePasswordSaveResult,
} from '../../../modules/luqma-password-manager';

const SAVED_LOGIN_KEY = 'luqma.saved-login.v1';

function isPasswordCredential(value: unknown): value is NativePasswordCredential {
  if (!value || typeof value !== 'object') return false;
  const credential = value as Partial<NativePasswordCredential>;
  return typeof credential.identifier === 'string'
    && credential.identifier.trim().length > 0
    && typeof credential.password === 'string'
    && credential.password.length > 0;
}

async function saveLocally(identifier: string, password: string): Promise<boolean> {
  try {
    await SecureStore.setItemAsync(
      SAVED_LOGIN_KEY,
      JSON.stringify({ identifier: identifier.trim(), password }),
      { keychainAccessible: SecureStore.WHEN_UNLOCKED_THIS_DEVICE_ONLY },
    );
    return true;
  } catch {
    return false;
  }
}

export const passwordManager = {
  isNativePickerAvailable: Platform.OS === 'android' && NativePasswordManager !== null,

  async save(identifier: string, password: string): Promise<NativePasswordSaveResult | 'unsupported'> {
    if (!identifier.trim() || !password) return 'unavailable';
    const savedLocally = await saveLocally(identifier, password);
    if (Platform.OS !== 'android' || !NativePasswordManager) return savedLocally ? 'saved' : 'unsupported';
    try {
      const result = await NativePasswordManager.savePassword(identifier, password);
      return savedLocally ? 'saved' : result;
    } catch {
      // Credential-provider failures must never turn a successful backend login into a failure.
      return savedLocally ? 'saved' : 'unavailable';
    }
  },

  async load(): Promise<NativePasswordCredential | null> {
    try {
      const raw = await SecureStore.getItemAsync(SAVED_LOGIN_KEY);
      if (!raw) return null;
      const credential: unknown = JSON.parse(raw);
      return isPasswordCredential(credential) ? credential : null;
    } catch {
      return null;
    }
  },

  async get(): Promise<NativePasswordCredential | null> {
    if (Platform.OS !== 'android' || !NativePasswordManager) return null;
    try {
      return await NativePasswordManager.getPassword();
    } catch {
      return null;
    }
  },
};
