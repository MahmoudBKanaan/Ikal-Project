import { beforeEach, describe, expect, it, vi } from 'vitest';

const reactNative = vi.hoisted(() => ({
  Platform: { OS: 'android', Version: 35 },
  Share: { share: vi.fn() },
  PermissionsAndroid: {
    PERMISSIONS: { WRITE_EXTERNAL_STORAGE: 'android.permission.WRITE_EXTERNAL_STORAGE' },
    RESULTS: { GRANTED: 'granted' },
    check: vi.fn().mockResolvedValue(false),
    request: vi.fn().mockResolvedValue('granted'),
  },
}));

const nativeDownloads = vi.hoisted(() => ({
  module: null as null | { savePdfToDownloads: ReturnType<typeof vi.fn> },
}));

const fileSystem = vi.hoisted(() => ({
  EncodingType: { Base64: 'base64' },
  cacheDirectory: 'file:///cache/',
  documentDirectory: 'file:///documents/',
  writeAsStringAsync: vi.fn(),
  StorageAccessFramework: {
    getUriForDirectoryInRoot: vi.fn(
      (name: string) => `content://root/${name}`,
    ),
    requestDirectoryPermissionsAsync: vi.fn(),
    createFileAsync: vi.fn(),
    writeAsStringAsync: vi.fn(),
  },
}));

const storage = vi.hoisted(() => ({
  getItem: vi.fn(),
  setItem: vi.fn(),
  removeItem: vi.fn(),
}));

vi.mock('react-native', () => reactNative);
vi.mock('../../../modules/luqma-downloads', () => ({
  get default() {
    return nativeDownloads.module;
  },
}));
vi.mock('expo-file-system/legacy', () => fileSystem);
vi.mock('@react-native-async-storage/async-storage', () => ({
  default: storage,
}));
vi.mock('./receipt', () => ({
  bytesToBase64: (bytes: Uint8Array) => Buffer.from(bytes).toString('base64'),
}));

import { openReceiptPdf, receiptStorageAccessRequired } from './open-receipt';

describe('openReceiptPdf', () => {
  const pdf = new Uint8Array([37, 80, 68, 70]);

  beforeEach(() => {
    vi.clearAllMocks();
    reactNative.Platform.OS = 'android';
    reactNative.Platform.Version = 35;
    nativeDownloads.module = null;
    fileSystem.cacheDirectory = 'file:///cache/';
    fileSystem.writeAsStringAsync.mockResolvedValue(undefined);
    fileSystem.StorageAccessFramework.requestDirectoryPermissionsAsync.mockResolvedValue(
      {
        granted: true,
        directoryUri: 'content://downloads',
      },
    );
    fileSystem.StorageAccessFramework.createFileAsync.mockResolvedValue(
      'content://downloads/simplified-tax-invoice-order-1.pdf',
    );
    fileSystem.StorageAccessFramework.writeAsStringAsync.mockResolvedValue(
      undefined,
    );
    storage.getItem.mockResolvedValue(null);
    storage.setItem.mockResolvedValue(undefined);
    storage.removeItem.mockResolvedValue(undefined);
    reactNative.Share.share.mockResolvedValue({ action: 'sharedAction' });
  });

  it('saves the PDF into user storage on Android instead of Share.share({ url })', async () => {
    await expect(openReceiptPdf('order-1', pdf, true)).resolves.toBe(
      'content://downloads/simplified-tax-invoice-order-1.pdf',
    );

    expect(fileSystem.writeAsStringAsync).toHaveBeenCalledWith(
      'file:///cache/simplified-tax-invoice-order-1.pdf',
      expect.any(String),
      { encoding: 'base64' },
    );
    expect(
      fileSystem.StorageAccessFramework.getUriForDirectoryInRoot,
    ).toHaveBeenCalledWith('Download');
    expect(
      fileSystem.StorageAccessFramework.requestDirectoryPermissionsAsync,
    ).toHaveBeenCalledWith('content://root/Download');
    expect(
      fileSystem.StorageAccessFramework.createFileAsync,
    ).toHaveBeenCalledWith(
      'content://downloads',
      'simplified-tax-invoice-order-1',
      'application/pdf',
    );
    expect(
      fileSystem.StorageAccessFramework.writeAsStringAsync,
    ).toHaveBeenCalledWith(
      'content://downloads/simplified-tax-invoice-order-1.pdf',
      expect.any(String),
      { encoding: 'base64' },
    );
    expect(reactNative.Share.share).not.toHaveBeenCalled();
    expect(storage.setItem).toHaveBeenCalledWith(
      'luqma.receipt-directory.v1',
      'content://downloads',
    );
  });

  it('reuses a previously granted Android download folder', async () => {
    storage.getItem.mockResolvedValue('content://saved-folder');
    fileSystem.StorageAccessFramework.createFileAsync.mockResolvedValue(
      'content://saved-folder/simplified-tax-invoice-order-1.pdf',
    );

    await openReceiptPdf('order-1', pdf, true);

    expect(
      fileSystem.StorageAccessFramework.requestDirectoryPermissionsAsync,
    ).not.toHaveBeenCalled();
    expect(
      fileSystem.StorageAccessFramework.createFileAsync,
    ).toHaveBeenCalledWith(
      'content://saved-folder',
      'simplified-tax-invoice-order-1',
      'application/pdf',
    );
  });

  it('re-asks for a folder when a stored Android directory can no longer be written', async () => {
    storage.getItem.mockResolvedValue('content://stale-folder');
    fileSystem.StorageAccessFramework.createFileAsync
      .mockRejectedValueOnce(new Error('Permission revoked'))
      .mockResolvedValueOnce(
        'content://downloads/simplified-tax-invoice-order-1.pdf',
      );

    await expect(openReceiptPdf('order-1', pdf, true)).resolves.toBe(
      'content://downloads/simplified-tax-invoice-order-1.pdf',
    );

    expect(storage.removeItem).toHaveBeenCalledWith(
      'luqma.receipt-directory.v1',
    );
    expect(
      fileSystem.StorageAccessFramework.requestDirectoryPermissionsAsync,
    ).toHaveBeenCalled();
  });

  it('fails closed when Android folder access is denied', async () => {
    fileSystem.StorageAccessFramework.requestDirectoryPermissionsAsync.mockResolvedValue(
      { granted: false },
    );

    await expect(openReceiptPdf('order-1', pdf, true)).rejects.toThrow(
      'A download folder is required to save the receipt',
    );
    expect(
      fileSystem.StorageAccessFramework.createFileAsync,
    ).not.toHaveBeenCalled();
  });

  it('shares a local file URL on iOS', async () => {
    reactNative.Platform.OS = 'ios';

    await expect(openReceiptPdf('order-1', pdf)).resolves.toBe(
      'file:///cache/simplified-tax-invoice-order-1.pdf',
    );

    expect(reactNative.Share.share).toHaveBeenCalledWith({
      url: 'file:///cache/simplified-tax-invoice-order-1.pdf',
      title: 'Simplified Tax Invoice',
    });
    expect(
      fileSystem.StorageAccessFramework.requestDirectoryPermissionsAsync,
    ).not.toHaveBeenCalled();
  });

  it('saves directly to Android Downloads without a folder prompt on modern Android', async () => {
    const savePdfToDownloads = vi
      .fn()
      .mockResolvedValue('content://media/downloads/42');
    nativeDownloads.module = { savePdfToDownloads };

    await expect(receiptStorageAccessRequired()).resolves.toBe(false);
    await expect(openReceiptPdf('order-1', pdf)).resolves.toBe(
      'content://media/downloads/42',
    );

    expect(savePdfToDownloads).toHaveBeenCalledWith(
      'simplified-tax-invoice-order-1.pdf',
      'JVBERg==',
    );
    expect(
      fileSystem.StorageAccessFramework.requestDirectoryPermissionsAsync,
    ).not.toHaveBeenCalled();
  });
});
