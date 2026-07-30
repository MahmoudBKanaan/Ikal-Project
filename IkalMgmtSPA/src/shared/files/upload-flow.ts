export interface UploadGrant {
  readonly uploadRequestId: string;
  readonly completionToken?: string;
  readonly safeDisplayFilename: string;
  readonly upload: {
    readonly uploadUrl: string;
    readonly expiresAt: string;
    readonly requiredHeaders: Readonly<Record<string, string>>;
  };
}

export interface UploadFlowDependencies<TRequest, TReceipt> {
  readonly requestUpload: (request: TRequest) => Promise<UploadGrant>;
  readonly uploadPrivate: (
    upload: UploadGrant["upload"],
    file: Blob,
  ) => Promise<void>;
  readonly completeUpload: (
    uploadRequestId: string,
    completionToken: string | undefined,
  ) => Promise<TReceipt>;
}

export async function directPrivateUpload(
  upload: UploadGrant["upload"],
  file: Blob,
  fetchImplementation: typeof fetch = fetch,
): Promise<void> {
  const response = await fetchImplementation(upload.uploadUrl, {
    method: "PUT",
    headers: upload.requiredHeaders,
    body: file,
    credentials: "omit",
  });
  if (!response.ok) throw new Error("Private upload failed");
}

export async function executeUploadFlow<TRequest, TReceipt>(
  request: TRequest,
  file: Blob,
  dependencies: UploadFlowDependencies<TRequest, TReceipt>,
): Promise<TReceipt> {
  const grant = await dependencies.requestUpload(request);
  await dependencies.uploadPrivate(grant.upload, file);
  return dependencies.completeUpload(
    grant.uploadRequestId,
    grant.completionToken,
  );
}
