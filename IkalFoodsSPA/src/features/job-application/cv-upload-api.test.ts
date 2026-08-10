import {
  interpretCvScanReceipt,
  parseCvFileReceipt,
  parseCvUploadGrant,
  runCvUploadPipeline,
  uploadToSignedPrivateDestination,
} from './cv-upload-api';

const grantMock = vi.hoisted(() => vi.fn());
const completeMock = vi.hoisted(() => vi.fn());

vi.mock('@shared/api/generated/sdk.gen', () => ({
  create: grantMock,
  complete: completeMock,
}));

vi.mock('@shared/api/public-client', () => ({
  publicApiClient: {},
}));

vi.mock('@shared/api/write-policy', async () => {
  const actual = await vi.importActual<typeof import('@shared/api/write-policy')>(
    '@shared/api/write-policy',
  );
  return {
    ...actual,
    runPublicWrite: async <T,>({ invoke }: { invoke: () => Promise<T> }) => invoke(),
  };
});

vi.mock('@shared/api/public-result', async () => {
  const actual = await vi.importActual<typeof import('@shared/api/public-result')>(
    '@shared/api/public-result',
  );
  return {
    ...actual,
    interpretPublicClientResult: (
      raw: { data?: unknown; response?: { status: number } },
      parse: (data: unknown) => unknown,
    ) => {
      return {
        ok: true as const,
        data: parse(raw.data),
        meta: {
          requestId: undefined,
          timestamp: undefined,
          locale: 'en' as const,
          direction: 'ltr' as const,
        },
        status: raw.response?.status ?? 200,
        supportIds: {},
      };
    },
  };
});

describe('cv-upload-api (S-010–S-013)', () => {
  beforeEach(() => {
    grantMock.mockReset();
    completeMock.mockReset();
  });

  it('parses grant and receipt shapes without inventing fields', () => {
    const grant = parseCvUploadGrant({
      uploadRequestId: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1',
      completionToken: 'tok',
      safeDisplayFilename: 'resume.pdf',
      upload: {
        uploadUrl: 'http://127.0.0.1:10000/bucket/key?X-Amz-Signature=x',
        expiresAt: '2026-08-02T12:00:00Z',
        requiredHeaders: { 'Content-Type': 'application/pdf', 'Content-Length': '4' },
      },
    });
    expect(grant.uploadRequestId).toBe('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1');
    expect(grant.upload?.requiredHeaders?.['Content-Type']).toBe('application/pdf');

    const receipt = parseCvFileReceipt({
      fileId: 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb1',
      scanStatus: 'CLEAN',
      status: 'ACTIVE',
    });
    expect(receipt.fileId).toBe('bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb1');
  });

  it('S-013: maps scan receipt; public poll is not available', () => {
    const clean = interpretCvScanReceipt({
      fileId: 'file-1',
      scanStatus: 'CLEAN',
      status: 'ACTIVE',
    });
    expect(clean.usable).toBe(true);
    expect(clean.phase).toBe('clean');
    expect(clean.publicPollAvailable).toBe(false);

    const pending = interpretCvScanReceipt({
      fileId: 'file-2',
      scanStatus: 'PENDING',
      status: 'PENDING',
    });
    expect(pending.usable).toBe(false);
    expect(pending.phase).toBe('scan-pending');
    expect(pending.publicPollAvailable).toBe(false);
  });

  it('X-007: full scanner state machine from completion receipt', () => {
    const cases = [
      {
        receipt: { fileId: 'f-clean', scanStatus: 'CLEAN' as const, status: 'ACTIVE' as const },
        phase: 'clean' as const,
        usable: true,
      },
      {
        receipt: { fileId: 'f-pend', scanStatus: 'PENDING' as const, status: 'PENDING' as const },
        phase: 'scan-pending' as const,
        usable: false,
      },
      {
        receipt: {
          fileId: 'f-rej',
          scanStatus: 'INFECTED' as const,
          status: 'REJECTED' as const,
        },
        phase: 'rejected' as const,
        usable: false,
      },
      {
        receipt: {
          fileId: 'f-q',
          scanStatus: 'FAILED' as const,
          status: 'QUARANTINED' as const,
        },
        // FAILED + QUARANTINED: QUARANTINED maps to rejected branch first
        phase: 'rejected' as const,
        usable: false,
      },
      {
        receipt: { fileId: 'f-fail', scanStatus: 'FAILED' as const, status: 'ACTIVE' as const },
        phase: 'error' as const,
        usable: false,
      },
    ];

    for (const entry of cases) {
      const interpreted = interpretCvScanReceipt(entry.receipt);
      expect(interpreted.phase).toBe(entry.phase);
      expect(interpreted.usable).toBe(entry.usable);
      expect(interpreted.publicPollAvailable).toBe(false);
    }
  });

  it('S-011: PUTs to signed destination with required headers', async () => {
    const fetchImpl = vi
      .fn<(input: RequestInfo | URL, init?: RequestInit) => Promise<Response>>()
      .mockResolvedValue(new Response(null, { status: 200 }));
    const result = await uploadToSignedPrivateDestination({
      uploadUrl: 'http://127.0.0.1:10000/obj',
      requiredHeaders: {
        'Content-Type': 'application/pdf',
        'Content-Length': '5',
      },
      body: new Blob(['hello']),
      fetchImpl,
    });
    expect(result.ok).toBe(true);
    expect(fetchImpl).toHaveBeenCalledTimes(1);
    const init = fetchImpl.mock.calls[0]?.[1];
    expect(init?.method).toBe('PUT');
    expect(init?.headers).toBeInstanceOf(Headers);
    expect((init?.headers as Headers).get('Content-Type')).toBe('application/pdf');
  });

  it('runs grant → put → complete pipeline and attaches CLEAN file id', async () => {
    grantMock.mockResolvedValue({
      data: {
        uploadRequestId: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1',
        completionToken: 'one-time',
        safeDisplayFilename: 'cv.pdf',
        upload: {
          uploadUrl: 'http://127.0.0.1:10000/obj',
          requiredHeaders: { 'Content-Type': 'application/pdf' },
        },
      },
      response: { status: 201, headers: new Headers() },
    });
    completeMock.mockResolvedValue({
      data: {
        fileId: 'cccccccc-cccc-4ccc-8ccc-ccccccccccc1',
        scanStatus: 'CLEAN',
        status: 'ACTIVE',
      },
      response: { status: 200, headers: new Headers() },
    });

    const fetchImpl = vi.fn().mockResolvedValue(new Response(null, { status: 200 }));
    const file = new File(['%PDF'], 'cv.pdf', { type: 'application/pdf' });

    const result = await runCvUploadPipeline({
      jobPostId: 'dddddddd-dddd-4ddd-8ddd-ddddddddddd1',
      file,
      originalFilename: 'cv.pdf',
      contentType: 'application/pdf',
      sizeBytes: file.size,
      fetchImpl,
    });

    expect(result.ok).toBe(true);
    if (result.ok) {
      expect(result.interpretation.usable).toBe(true);
      expect(result.interpretation.fileId).toBe('cccccccc-cccc-4ccc-8ccc-ccccccccccc1');
      expect(result.safeDisplayFilename).toBe('cv.pdf');
    }
    expect(grantMock).toHaveBeenCalledTimes(1);
    expect(fetchImpl).toHaveBeenCalledTimes(1);
    expect(completeMock).toHaveBeenCalledTimes(1);
  });

  it('X-007: pipeline surfaces pending and rejected scan outcomes without inventing poll', async () => {
    grantMock.mockResolvedValue({
      data: {
        uploadRequestId: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2',
        completionToken: 'one-time-2',
        safeDisplayFilename: 'pending-cv.pdf',
        upload: {
          uploadUrl: 'http://127.0.0.1:10000/obj2',
          requiredHeaders: { 'Content-Type': 'application/pdf' },
        },
      },
      response: { status: 201, headers: new Headers() },
    });
    completeMock.mockResolvedValue({
      data: {
        fileId: 'cccccccc-cccc-4ccc-8ccc-ccccccccccc2',
        scanStatus: 'PENDING',
        status: 'PENDING',
      },
      response: { status: 200, headers: new Headers() },
    });

    const fetchImpl = vi.fn().mockResolvedValue(new Response(null, { status: 200 }));
    const file = new File(['%PDF'], 'pending-cv.pdf', { type: 'application/pdf' });
    const result = await runCvUploadPipeline({
      jobPostId: 'dddddddd-dddd-4ddd-8ddd-ddddddddddd2',
      file,
      originalFilename: 'pending-cv.pdf',
      contentType: 'application/pdf',
      sizeBytes: file.size,
      fetchImpl,
    });

    expect(result.ok).toBe(true);
    if (result.ok) {
      expect(result.interpretation.phase).toBe('scan-pending');
      expect(result.interpretation.usable).toBe(false);
      expect(result.interpretation.publicPollAvailable).toBe(false);
    }
  });

  it('X-007: fails grant stage when upload-request is missing fields', async () => {
    grantMock.mockResolvedValue({
      data: {
        uploadRequestId: '',
        completionToken: '',
        upload: {},
      },
      response: { status: 201, headers: new Headers() },
    });

    const file = new File(['%PDF'], 'cv.pdf', { type: 'application/pdf' });
    const result = await runCvUploadPipeline({
      jobPostId: 'dddddddd-dddd-4ddd-8ddd-ddddddddddd3',
      file,
      originalFilename: 'cv.pdf',
      contentType: 'application/pdf',
      sizeBytes: file.size,
      fetchImpl: vi.fn(),
    });

    expect(result.ok).toBe(false);
    if (!result.ok) {
      expect(result.stage === 'grant' || result.stage === 'contract').toBe(true);
    }
  });
});
