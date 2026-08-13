import { Platform } from 'react-native';
import NativePasswordManager, {
  type NativePasswordCredential,
  type NativePasswordSaveResult,
} from '../../../modules/luqma-password-manager';

export const passwordManager = {
  isNativePickerAvailable: Platform.OS === 'android' && NativePasswordManager !== null,

  async save(identifier: string, password: string): Promise<NativePasswordSaveResult | 'unsupported'> {
    if (Platform.OS !== 'android' || !NativePasswordManager) return 'unsupported';
    try {
      return await NativePasswordManager.savePassword(identifier, password);
    } catch {
      // Credential-provider failures must never turn a successful backend login into a failure.
      return 'unavailable';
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
