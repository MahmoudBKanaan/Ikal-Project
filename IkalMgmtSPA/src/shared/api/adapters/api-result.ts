import type {
  ApiError,
  ApiMeta,
  ApiResponse,
} from "@shared/api/contracts/api-response";

export class ApiOperationError extends Error {
  override readonly name = "ApiOperationError";

  constructor(
    readonly apiError: ApiError,
    readonly meta: ApiMeta,
  ) {
    super(apiError.message);
  }
}

export interface DomainResult<T> {
  readonly value: T;
  readonly meta: ApiMeta;
}

export function unwrapApiResponse<T>(
  response: ApiResponse<T>,
): DomainResult<T> {
  if (!response.success) {
    throw new ApiOperationError(response.error, response.meta);
  }
  return Object.freeze({ value: response.data, meta: response.meta });
}
