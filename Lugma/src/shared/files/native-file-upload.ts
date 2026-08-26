import { headersForBinaryUpload } from './upload-headers';

export async function prepareLocalUploadFile(
  uri: string,
): Promise<{ uri: string; sizeBytes: number }> {
  const response = await fetch(uri);
  if (!response.ok) {
    throw new Error('The selected attachment could not be read');
  }
  const sizeBytes = (await response.blob()).size;
  if (sizeBytes <= 0) {
    throw new Error('The selected attachment could not be read');
  }
  return { uri, sizeBytes };
}

export async function getLocalFileSize(uri: string): Promise<number> {
  return (await prepareLocalUploadFile(uri)).sizeBytes;
}

export async function uploadLocalFile(
  uploadUrl: string,
  fileUri: string,
  headers: Record<string, string>,
): Promise<number> {
  const localResponse = await fetch(fileUri);
  if (!localResponse.ok) {
    throw new Error('The selected attachment could not be read');
  }
  const result = await fetch(uploadUrl, {
    method: 'PUT',
    headers: headersForBinaryUpload(headers),
    body: await localResponse.blob(),
  });
  return result.status;
}
