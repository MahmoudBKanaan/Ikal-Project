/**
 * The only application-source bridge to the browser Fetch API.
 *
 * Keeping the primitive here makes every network caller pass through a
 * reviewed transport boundary, while still allowing tests to inject a fetch
 * implementation without installing a second HTTP client.
 */
export type FetchImplementation = typeof fetch;

export function transportFetch(
  implementation: FetchImplementation | undefined,
  input: RequestInfo | URL,
  init?: RequestInit,
): Promise<Response> {
  const selected = implementation ?? globalThis.fetch;
  return selected(input, init);
}

export async function readUnknownJson(response: Response): Promise<unknown> {
  return response.json() as Promise<unknown>;
}
