import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '@/shared/api/errors';
import { loadStartupContent } from './startup-service';

const { reads } = vi.hoisted(() => ({ reads: { brand: vi.fn(), mobileConfig: vi.fn(), onboarding: vi.fn() } }));
vi.mock('@/shared/api/endpoints', () => ({ reads }));

describe('loadStartupContent integration boundary', () => {
  beforeEach(() => { vi.clearAllMocks(); reads.brand.mockResolvedValue({}); reads.mobileConfig.mockResolvedValue({}); reads.onboarding.mockResolvedValue({}); });
  it('loads brand, mobile configuration, and onboarding in one bootstrap', async () => {
    await expect(loadStartupContent()).resolves.toEqual({ brandAvailable: true, mobileConfigAvailable: true, onboardingAvailable: true, degraded: false });
    expect(reads.brand).toHaveBeenCalledOnce(); expect(reads.mobileConfig).toHaveBeenCalledOnce(); expect(reads.onboarding).toHaveBeenCalledOnce();
  });
  it('supports the current backend while optional KB endpoints are not published', async () => {
    reads.mobileConfig.mockRejectedValue(new ApiError('NOT_FOUND', 'missing', 404)); reads.onboarding.mockRejectedValue(new ApiError('NOT_FOUND', 'missing', 404));
    await expect(loadStartupContent()).resolves.toMatchObject({ brandAvailable: true, mobileConfigAvailable: false, onboardingAvailable: false, degraded: true });
  });
  it('does not hide connectivity or server failures', async () => {
    reads.brand.mockRejectedValue(new ApiError('OFFLINE', 'offline'));
    await expect(loadStartupContent()).rejects.toMatchObject({ code: 'OFFLINE' });
  });
});
