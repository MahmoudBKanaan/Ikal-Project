import { reads } from '@/shared/api/endpoints';
import { ApiError } from '@/shared/api/errors';

export interface StartupResult { brandAvailable: boolean; mobileConfigAvailable: boolean; onboardingAvailable: boolean; degraded: boolean }

const STARTUP_DEADLINE_MS = 10_000;

async function withStartupDeadline<T>(operation: Promise<T>): Promise<T> {
  let timeout: ReturnType<typeof setTimeout> | undefined;
  const deadline = new Promise<never>((_, reject) => {
    timeout = setTimeout(
      () => reject(new ApiError('TIMEOUT', 'Startup content request timed out')),
      STARTUP_DEADLINE_MS,
    );
  });

  try {
    return await Promise.race([operation, deadline]);
  } finally {
    if (timeout) clearTimeout(timeout);
  }
}

async function optionalRead(read: () => Promise<unknown>): Promise<boolean> {
  try { await read(); return true; }
  catch (error) { if (error instanceof ApiError && error.code === 'NOT_FOUND') return false; throw error; }
}

export async function loadStartupContent(): Promise<StartupResult> {
  return withStartupDeadline((async () => {
    await reads.brand<unknown>();
    const [mobileConfigAvailable, onboardingAvailable] = await Promise.all([
      optionalRead(() => reads.mobileConfig<unknown>()),
      optionalRead(() => reads.onboarding<unknown>()),
    ]);
    return { brandAvailable: true, mobileConfigAvailable, onboardingAvailable, degraded: !mobileConfigAvailable || !onboardingAvailable };
  })());
}
