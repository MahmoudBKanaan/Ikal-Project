export interface ApiMetaFixture {
  readonly requestId: string;
  readonly timestamp: string;
  readonly locale: "en" | "ar";
  readonly direction: "LTR" | "RTL";
}

export interface ApiSuccessFixture<T> {
  readonly success: true;
  readonly data: T;
  readonly error: null;
  readonly meta: ApiMetaFixture;
}

export function apiSuccess<T>(data: T): ApiSuccessFixture<T> {
  return {
    success: true,
    data,
    error: null,
    meta: {
      requestId: "00000000-0000-4000-8000-000000000001",
      timestamp: "2026-01-01T00:00:00Z",
      locale: "en",
      direction: "LTR",
    },
  };
}
