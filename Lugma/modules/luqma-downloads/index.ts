import { requireOptionalNativeModule } from 'expo-modules-core';

export interface LuqmaDownloadsNativeModule {
  savePdfToDownloads(filename: string, base64: string): Promise<string>;
}

export default requireOptionalNativeModule<LuqmaDownloadsNativeModule>(
  'LuqmaDownloads',
);
