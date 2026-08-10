import { z } from 'zod';

import type { APIRequestContext } from '@playwright/test';

const healthSchema = z.object({ status: z.literal('UP') });

export const publicEnvelopeSchema = z.object({
  success: z.literal(true),
  data: z.unknown(),
  meta: z.looseObject({ requestId: z.string().min(1) }),
});

async function parseJsonBody(response: { text: () => Promise<string> }): Promise<unknown> {
  try {
    // Prefer text() once — Playwright bodies are single-consume.
    const text = await response.text();
    return JSON.parse(text) as unknown;
  } catch {
    return null;
  }
}

/**
 * Local backend readiness for E2E skip guards.
 * Prefer actuator readiness; fall back to a cheap public read so a flaky
 * actuator content-type or brief 502 does not soft-skip the whole pack.
 */
export async function backendReady(request: APIRequestContext): Promise<boolean> {
  try {
    const readiness = await request.get('/actuator/health/readiness', {
      headers: { Accept: 'application/json' },
      timeout: 5_000,
    });
    if (readiness.ok()) {
      const payload = await parseJsonBody(readiness);
      if (healthSchema.safeParse(payload).success) return true;
    }
  } catch {
    // try public API fallback
  }

  try {
    const home = await request.get('/api/v1/public/pages/home', {
      headers: {
        Accept: 'application/json',
        'Accept-Language': 'en',
        'X-Request-Id': crypto.randomUUID(),
      },
      timeout: 8_000,
    });
    if (!home.ok()) return false;
    const body = await parseJsonBody(home);
    return publicEnvelopeSchema.safeParse(body).success;
  } catch {
    return false;
  }
}

export async function getPublicJson(
  request: APIRequestContext,
  path: string,
  locale: 'ar' | 'en' = 'en',
): Promise<{ ok: boolean; status: number; body: unknown }> {
  const response = await request.get(path, {
    headers: {
      Accept: 'application/json',
      'Accept-Language': locale,
      'X-Request-Id': crypto.randomUUID(),
    },
    timeout: 20_000,
  });
  let body: unknown;
  try {
    body = await response.json();
  } catch {
    body = null;
  }
  return { ok: response.ok(), status: response.status(), body };
}

/** Minimal valid-enough PDF bytes for local CV upload drills (dev scanner treats ordinary names as CLEAN). */
export function minimalPdfBytes(): Buffer {
  const pdf = `%PDF-1.1
1 0 obj<< /Type /Catalog /Pages 2 0 R >>endobj
2 0 obj<< /Type /Pages /Kids [3 0 R] /Count 1 >>endobj
3 0 obj<< /Type /Page /Parent 2 0 R /MediaBox [0 0 200 200] /Contents 4 0 R >>endobj
4 0 obj<< /Length 44 >>stream
BT /F1 12 Tf 50 150 Td (Ikal CV) Tj ET
endstream
endobj
xref
0 5
0000000000 65535 f 
0000000009 00000 n 
0000000058 00000 n 
0000000115 00000 n 
0000000206 00000 n 
trailer<< /Size 5 /Root 1 0 R >>
startxref
300
%%EOF
`;
  return Buffer.from(pdf, 'utf8');
}
