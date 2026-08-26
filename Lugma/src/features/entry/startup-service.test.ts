import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '@/shared/api/errors';
import { loadStartupContent } from './startup-service';

const { reads } = vi.hoisted(() => ({ reads: { brand: vi.fn(), mobileConfig: vi.fn(), onboarding: vi.fn() } }));
vi.mock('@/shared/api/endpoints', () => ({ reads }));

describe('loadStartupContent integration boundary', () => {
  beforeEach(() => { vi.clearAllMocks(); reads.brand.mockResolvedValue({}); reads.mobileConfig.mockResolvedValue({}); reads.onboarding.mockResolvedValue({}); });
  it('loads only the brand dependency used to gate startup', async () => {
    await expect(loadStartupContent()).resolves.toEqual({ brandAvailable: true, mobileConfigAvailable: false, onboardingAvailable: false, degraded: false });
    expect(reads.brand).toHaveBeenCalledOnce();
    expect(reads.mobileConfig).not.toHaveBeenCalled();
    expect(reads.onboarding).not.toHaveBeenCalled();
  });
  it('does not hide connectivity or server failures', async () => {
    reads.brand.mockRejectedValue(new ApiError('OFFLINE', 'offline'));
    await expect(loadStartupContent()).rejects.toMatchObject({ code: 'OFFLINE' });
  });
});
