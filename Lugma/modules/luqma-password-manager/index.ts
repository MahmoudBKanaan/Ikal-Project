import { requireOptionalNativeModule } from 'expo-modules-core';

export type NativePasswordSaveResult = 'saved' | 'cancelled' | 'unavailable';

export interface NativePasswordCredential {
  identifier: string;
  password: string;
}

interface LuqmaPasswordManagerNativeModule {
  savePassword(identifier: string, password: string): Promise<NativePasswordSaveResult>;
  getPassword(): Promise<NativePasswordCredential | null>;
}

export default requireOptionalNativeModule<LuqmaPasswordManagerNativeModule>('LuqmaPasswordManager');
