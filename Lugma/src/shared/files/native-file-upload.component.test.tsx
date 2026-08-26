import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import {
  copyAsync,
  getInfoAsync,
  uploadAsync,
} from 'expo-file-system/legacy';

import {
  getLocalFileSize,
  prepareLocalUploadFile,
  uploadLocalFile,
} from './native-file-upload.native';

jest.mock('expo-file-system/legacy', () => ({
  FileSystemUploadType: { BINARY_CONTENT: 0 },
  cacheDirectory: 'file:///cache/',
  copyAsync: jest.fn(),
  getInfoAsync: jest.fn(),
  uploadAsync: jest.fn(),
}));

describe('native file upload', () => {
  beforeEach(() => {
    jest.mocked(getInfoAsync).mockReset();
    jest.mocked(uploadAsync).mockReset();
    jest.mocked(copyAsync).mockReset();
    jest.mocked(copyAsync).mockResolvedValue(undefined as never);
  });

  it('reads native file metadata and uploads the file as a binary PUT', async () => {
    jest.mocked(getInfoAsync).mockResolvedValue({
      exists: true,
      isDirectory: false,
      modificationTime: 0,
      size: 7,
      uri: 'file:///receipt.pdf',
    });
    jest.mocked(uploadAsync).mockResolvedValue({
      body: '',
      headers: {},
      mimeType: null,
      status: 200,
    });

    await expect(getLocalFileSize('file:///receipt.pdf')).resolves.toBe(7);
    await expect(
      uploadLocalFile('https://storage.test/upload', 'file:///receipt.pdf', {
        'Content-Type': 'application/pdf',
        'Content-Length': '999',
      }),
    ).resolves.toBe(200);

    expect(copyAsync).not.toHaveBeenCalled();
    expect(uploadAsync).toHaveBeenCalledWith(
      'https://storage.test/upload',
      'file:///receipt.pdf',
      {
        headers: { 'Content-Type': 'application/pdf' },
        httpMethod: 'PUT',
        uploadType: 0,
      },
    );
  });

  it('copies an Android content URI to cache before measuring and uploading', async () => {
    jest.mocked(getInfoAsync).mockResolvedValue({
      exists: true,
      isDirectory: false,
      modificationTime: 0,
      size: 2048,
      uri: 'file:///cache/copied',
    });
    jest.mocked(uploadAsync).mockResolvedValue({
      body: '',
      headers: {},
      mimeType: null,
      status: 200,
    });

    const prepared = await prepareLocalUploadFile(
      'content://media/external/images/media/44.jpg',
    );
    expect(prepared.sizeBytes).toBe(2048);
    expect(prepared.uri.startsWith('file:///cache/luqma-upload-')).toBe(true);
    expect(copyAsync).toHaveBeenCalledWith({
      from: 'content://media/external/images/media/44.jpg',
      to: prepared.uri,
    });

    await expect(
      uploadLocalFile(
        'https://storage.test/upload',
        'content://media/external/images/media/44.jpg',
        { 'Content-Type': 'image/jpeg', 'Content-Length': '12' },
      ),
    ).resolves.toBe(200);
    expect(jest.mocked(uploadAsync).mock.calls[0]?.[1]).toMatch(
      /^file:\/\/\/cache\/luqma-upload-/,
    );
    expect(jest.mocked(uploadAsync).mock.calls[0]?.[2]).toEqual({
      headers: { 'Content-Type': 'image/jpeg' },
      httpMethod: 'PUT',
      uploadType: 0,
    });
  });

  it('rejects a missing local file before requesting an upload', async () => {
    jest.mocked(getInfoAsync).mockResolvedValue({
      exists: false,
      isDirectory: false,
      uri: 'file:///missing.pdf',
    });

    await expect(getLocalFileSize('file:///missing.pdf')).rejects.toThrow(
      'could not be read',
    );
    expect(uploadAsync).not.toHaveBeenCalled();
  });

  it('rejects empty files after copying a content URI', async () => {
    jest.mocked(getInfoAsync).mockResolvedValue({
      exists: true,
      isDirectory: false,
      modificationTime: 0,
      size: 0,
      uri: 'file:///cache/empty',
    });

    await expect(
      prepareLocalUploadFile('content://media/external/images/media/empty.jpg'),
    ).rejects.toThrow('could not be read');
    expect(uploadAsync).not.toHaveBeenCalled();
  });
});
