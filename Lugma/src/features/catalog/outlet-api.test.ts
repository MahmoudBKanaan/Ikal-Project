import { describe, expect, it, vi } from 'vitest';
import { defaultOutlet, type PublicOutlet } from './outlet-api';

vi.mock('@/shared/api/http', () => ({ apiRequest: vi.fn() }));
vi.mock('@/shared/config/runtime', () => ({ runtime: { brandCode: 'LUQMA' } }));

const outlet = (id: string, isDefault: boolean): PublicOutlet => ({
  id,
  isDefault,
  nameEn: id,
  nameAr: id,
  displayName: id,
  outletType: 'PHYSICAL_BRANCH',
});

describe('defaultOutlet', () => {
  it('uses the outlet designated by the backend', () => {
    expect(defaultOutlet([outlet('one', false), outlet('two', true)])?.id).toBe('two');
  });

  it('does not invent a default when the backend contract is broken', () => {
    expect(defaultOutlet([outlet('one', false)])).toBeUndefined();
  });
});
