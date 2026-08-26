import {
  FileSystemUploadType,
  cacheDirectory,
  copyAsync,
  getInfoAsync,
  uploadAsync,
} from 'expo-file-system/legacy';

import { headersForBinaryUpload } from './upload-headers';

function isContentUri(uri: string): boolean {
  return /^content:\/\//i.test(uri);
}

async function ensureReadableFileUri(uri: string): Promise<string> {
  if (!isContentUri(uri)) {
    return uri;
  }
  if (!cacheDirectory) {
    throw new Error('The selected attachment could not be read');
  }
  const destination = `${cacheDirectory}luqma-upload-${Date.now()}-${Math.random()
    .toString(36)
    .slice(2, 10)}`;
  try {
    await copyAsync({ from: uri, to: destination });
  } catch {
    throw new Error('The selected attachment could not be read');
  }
  return destination;
}

async function readExistingFileSize(uri: string): Promise<number> {
  const fileInfo = await getInfoAsync(uri);
  if (!fileInfo.exists || fileInfo.isDirectory || fileInfo.size == null) {
    throw new Error('The selected attachment could not be read');
  }
  if (fileInfo.size <= 0) {
    throw new Error('The selected attachment could not be read');
  }
  return fileInfo.size;
}

export async function prepareLocalUploadFile(
  uri: string,
): Promise<{ uri: string; sizeBytes: number }> {
  const readableUri = await ensureReadableFileUri(uri);
  return { uri: readableUri, sizeBytes: await readExistingFileSize(readableUri) };
}

export async function getLocalFileSize(uri: string): Promise<number> {
  return (await prepareLocalUploadFile(uri)).sizeBytes;
}

export async function uploadLocalFile(
  uploadUrl: string,
  fileUri: string,
  headers: Record<string, string>,
): Promise<number> {
  const readableUri = await ensureReadableFileUri(fileUri);
  await readExistingFileSize(readableUri);
  try {
    const result = await uploadAsync(uploadUrl, readableUri, {
      httpMethod: 'PUT',
      headers: headersForBinaryUpload(headers),
      uploadType: FileSystemUploadType.BINARY_CONTENT,
    });
    return result.status;
  } catch (error) {
    const detail = error instanceof Error ? error.message : '';
    if (/exist|read|permission|uri|file/i.test(detail)) {
      throw new Error('The selected attachment could not be read');
    }
    throw new Error('The object-storage upload failed');
  }
}
