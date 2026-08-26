import AsyncStorage from '@react-native-async-storage/async-storage';
import {
  EncodingType,
  StorageAccessFramework,
  cacheDirectory,
  documentDirectory,
  writeAsStringAsync,
} from 'expo-file-system/legacy';
import {
  PermissionsAndroid,
  Platform,
  Share,
} from 'react-native';
import LuqmaDownloads, {
  type LuqmaDownloadsNativeModule,
} from '../../../modules/luqma-downloads';
import { bytesToBase64 } from './receipt';

const RECEIPT_DIRECTORY_KEY = 'luqma.receipt-directory.v1';

export class ReceiptStorageAccessRequiredError extends Error {
  constructor() {
    super('Storage access must be approved before saving the receipt');
    this.name = 'ReceiptStorageAccessRequiredError';
  }
}

export async function receiptStorageAccessRequired(): Promise<boolean> {
  if (Platform.OS !== 'android') return false;
  if (downloadsModule() && Number(Platform.Version) >= 29) return false;
  if (downloadsModule()) {
    return !(await PermissionsAndroid.check(
      PermissionsAndroid.PERMISSIONS.WRITE_EXTERNAL_STORAGE,
    ));
  }
  return true;
}

export async function openReceiptPdf(
  orderId: string,
  bytes: Uint8Array,
  storageAccessApproved = false,
) {
  const filename = receiptFilename(orderId);
  const localPath = await writeLocalReceipt(filename, bytes);

  // React Native's Share.share({ url }) is iOS-only. On Android it rejects
  // because a message is required and the local PDF is never attached.
  if (Platform.OS === 'android') {
    return saveReceiptToAndroidDownloads(
      filename,
      orderId,
      bytes,
      storageAccessApproved,
    );
  }

  await Share.share({
    url: localPath,
    title: 'Simplified Tax Invoice',
  });
  return localPath;
}

async function saveReceiptToAndroidDownloads(
  filename: string,
  orderId: string,
  bytes: Uint8Array,
  storageAccessApproved: boolean,
) {
  const nativeDownloads = downloadsModule();
  if (nativeDownloads) {
    if (Number(Platform.Version) < 29) {
      const granted = await ensureLegacyStoragePermission(storageAccessApproved);
      if (!granted) throw new Error('Storage access was not granted');
    }
    return nativeDownloads.savePdfToDownloads(filename, bytesToBase64(bytes));
  }
  if (!storageAccessApproved) throw new ReceiptStorageAccessRequiredError();
  return saveReceiptToUserStorage(orderId, bytes);
}

function downloadsModule(): LuqmaDownloadsNativeModule | undefined {
  return LuqmaDownloads ?? undefined;
}

async function ensureLegacyStoragePermission(approved: boolean) {
  const permission = PermissionsAndroid.PERMISSIONS.WRITE_EXTERNAL_STORAGE;
  if (await PermissionsAndroid.check(permission)) return true;
  if (!approved) throw new ReceiptStorageAccessRequiredError();
  return (
    (await PermissionsAndroid.request(permission)) ===
    PermissionsAndroid.RESULTS.GRANTED
  );
}

export function receiptFilename(orderId: string) {
  return `simplified-tax-invoice-${orderId}.pdf`;
}

async function writeLocalReceipt(filename: string, bytes: Uint8Array) {
  const directory = cacheDirectory ?? documentDirectory;
  if (!directory) {
    throw new Error('No cache directory is available');
  }
  const path = `${directory}${filename}`;
  await writeAsStringAsync(path, bytesToBase64(bytes), {
    encoding: EncodingType.Base64,
  });
  return path;
}

async function saveReceiptToUserStorage(orderId: string, bytes: Uint8Array) {
  const displayName = `simplified-tax-invoice-${orderId}`;
  const directoryUri = await resolveDownloadDirectory();
  try {
    return await writeSafPdf(directoryUri, displayName, bytes);
  } catch {
    await AsyncStorage.removeItem(RECEIPT_DIRECTORY_KEY);
    const retryUri = await requestDownloadDirectory();
    return writeSafPdf(retryUri, displayName, bytes);
  }
}

async function resolveDownloadDirectory() {
  const stored = await AsyncStorage.getItem(RECEIPT_DIRECTORY_KEY);
  if (stored) return stored;
  return requestDownloadDirectory();
}

async function requestDownloadDirectory() {
  const initial = StorageAccessFramework.getUriForDirectoryInRoot('Download');
  const permissions =
    await StorageAccessFramework.requestDirectoryPermissionsAsync(initial);
  if (!permissions.granted || !permissions.directoryUri) {
    throw new Error('A download folder is required to save the receipt');
  }
  await AsyncStorage.setItem(RECEIPT_DIRECTORY_KEY, permissions.directoryUri);
  return permissions.directoryUri;
}

async function writeSafPdf(
  directoryUri: string,
  displayName: string,
  bytes: Uint8Array,
) {
  const fileUri = await StorageAccessFramework.createFileAsync(
    directoryUri,
    displayName,
    'application/pdf',
  );
  await StorageAccessFramework.writeAsStringAsync(
    fileUri,
    bytesToBase64(bytes),
    { encoding: EncodingType.Base64 },
  );
  return fileUri;
}
