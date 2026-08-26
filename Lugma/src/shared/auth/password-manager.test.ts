import { beforeEach, describe, expect, it, vi } from 'vitest';

const secureStore = vi.hoisted(() => ({
  getItemAsync: vi.fn(),
  setItemAsync: vi.fn(),
}));

vi.mock('expo-secure-store', () => ({
  ...secureStore,
  WHEN_UNLOCKED_THIS_DEVICE_ONLY: 1,
}));
vi.mock('react-native', () => ({ Platform: { OS: 'ios' } }));
vi.mock('../../../modules/luqma-password-manager', () => ({ default: null }));

// The module must be imported after its native dependencies are replaced by test doubles.
// eslint-disable-next-line import/first
import { passwordManager } from './password-manager';

describe('passwordManager', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    secureStore.setItemAsync.mockResolvedValue(undefined);
    secureStore.getItemAsync.mockResolvedValue(null);
  });

  it('saves a reusable login only in protected device storage', async () => {
    await expect(passwordManager.save(' returning@example.test ', 'safe-password')).resolves.toBe('saved');

    expect(secureStore.setItemAsync).toHaveBeenCalledWith(
      'luqma.saved-login.v1',
      JSON.stringify({ identifier: 'returning@example.test', password: 'safe-password' }),
      { keychainAccessible: 1 },
    );
  });

  it('loads and validates the protected saved login', async () => {
    secureStore.getItemAsync.mockResolvedValue(JSON.stringify({
      identifier: 'returning@example.test',
      password: 'safe-password',
    }));

    await expect(passwordManager.load()).resolves.toEqual({
      identifier: 'returning@example.test',
      password: 'safe-password',
    });
  });

  it.each(['not-json', '{}', '{"identifier":"","password":"safe-password"}'])(
    'ignores invalid protected credential data: %s',
    async raw => {
      secureStore.getItemAsync.mockResolvedValue(raw);
      await expect(passwordManager.load()).resolves.toBeNull();
    },
  );
});
