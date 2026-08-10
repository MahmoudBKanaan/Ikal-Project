import { expect, test } from '@playwright/test';
import { z } from 'zod';

import { backendReady } from './helpers/backend';

/**
 * X-014 companion: SPA Vite proxy reaches the local backend without rewriting API paths.
 * Soft-skips when readiness is down so offline workstations can still run the wider e2e pack.
 */

const healthSchema = z.object({ status: z.literal('UP') });
const pageEnvelopeSchema = z.object({
  success: z.literal(true),
  data: z.object({ slug: z.literal('home') }),
  meta: z.object({ requestId: z.uuid() }),
});

test('Public SPA proxy reaches the local backend without rewriting API paths', async ({
  request,
}) => {
  const ready = await backendReady(request);
  test.skip(!ready, 'Local backend not ready at /actuator/health/readiness');

  const healthResponse = await request.get('/actuator/health/readiness', {
    headers: { Accept: 'application/json' },
  });
  expect(healthResponse.ok()).toBe(true);
  const healthPayload: unknown = await healthResponse.json();
  expect(healthSchema.parse(healthPayload).status).toBe('UP');

  const requestId = '30000000-0000-4000-8000-000000000001';
  const pageResponse = await request.get('/api/v1/public/pages/home', {
    headers: { 'Accept-Language': 'ar', 'X-Request-Id': requestId },
  });
  expect(pageResponse.ok()).toBe(true);
  expect(pageResponse.headers()['x-request-id']).toBe(requestId);
  const responsePayload: unknown = await pageResponse.json();
  const envelope = pageEnvelopeSchema.parse(responsePayload);
  expect(envelope).toMatchObject({
    success: true,
    data: { slug: 'home' },
    meta: { requestId },
  });
});
