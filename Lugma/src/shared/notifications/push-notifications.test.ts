import { beforeEach, describe, expect, it, vi } from 'vitest';

const state = vi.hoisted(() => ({
  storage: new Map<string, string>(),
  apiRequest: vi.fn(),
  locale: 'en' as 'ar' | 'en',
  routePush: vi.fn(),
  responseListener: undefined as ((response: unknown) => void) | undefined,
  removeListener: vi.fn(),
  extra: {} as { environment?: string },
}));

vi.mock('@react-native-async-storage/async-storage', () => ({
  default: {
    getItem: vi.fn(async (key: string) => state.storage.get(key) ?? null),
    setItem: vi.fn(async (key: string, value: string) => { state.storage.set(key, value); }),
    removeItem: vi.fn(async (key: string) => { state.storage.delete(key); }),
  },
}));
vi.mock('expo-constants', () => ({
  default: { easConfig: { projectId: 'test-project' }, expoConfig: { extra: state.extra } },
}));
vi.mock('expo-router', () => ({ router: { push: state.routePush } }));
vi.mock('react-native', () => ({ Platform: { OS: 'android' } }));
vi.mock('@/shared/auth/session-store', () => ({
  loadSession: vi.fn(async () => ({ userId: 'user-1', expiresAt: Date.now() + 60_000 })),
}));
vi.mock('@/shared/i18n', () => ({ getLocale: () => state.locale }));
vi.mock('@/shared/api/http', () => ({
  apiRequest: state.apiRequest,
  jsonBody: (value: unknown) => ({
    headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(value),
  }),
}));
vi.mock('expo-notifications', () => ({
  AndroidImportance: { HIGH: 4 },
  setNotificationHandler: vi.fn(),
  setNotificationChannelAsync: vi.fn(async () => undefined),
  getPermissionsAsync: vi.fn(async () => ({ granted: true })),
  requestPermissionsAsync: vi.fn(async () => ({ granted: true })),
  getExpoPushTokenAsync: vi.fn(async () => ({ data: 'ExpoPushToken[test-device]' })),
  getLastNotificationResponseAsync: vi.fn(async () => null),
  addNotificationResponseReceivedListener: vi.fn((listener: (response: unknown) => void) => {
    state.responseListener = listener;
    return { remove: state.removeListener };
  }),
}));

import {
  installNotificationResponseHandler,
  loadNotificationPreference,
  setPushNotificationsEnabled,
  synchronizePushNotifications,
} from './push-notifications';

describe('Luqma push notification synchronization', () => {
  const apiCalls = () => state.apiRequest.mock.calls as unknown as Array<[
    string,
    { method?: string; body?: string } | undefined,
  ]>;

  beforeEach(() => {
    state.storage.clear();
    state.apiRequest.mockReset();
    state.routePush.mockReset();
    state.removeListener.mockReset();
    state.responseListener = undefined;
    state.locale = 'en';
    delete state.extra.environment;
    state.apiRequest.mockImplementation(async (path: string) => {
      if (path === '/api/v1/customer/preferences') {
        return { success: true, data: { notificationsEnabled: true, preferredLocale: 'en' } };
      }
      if (path === '/api/v1/customer/push-devices') {
        return { success: true, data: { id: 'device-1', platform: 'ANDROID', locale: 'en', active: true } };
      }
      return undefined;
    });
  });

  it('defaults notifications to enabled and registers the device in the app language', async () => {
    expect(await loadNotificationPreference()).toBe(true);

    await synchronizePushNotifications();

    const preferenceWrite = apiCalls().find(
      ([path, options]) => path === '/api/v1/customer/preferences' && options?.method === 'PUT');
    expect(JSON.parse(preferenceWrite?.[1]?.body as string)).toEqual({
      notificationsEnabled: true,
      preferredLocale: 'en',
    });
    const registration = apiCalls().find(
      ([path]) => path === '/api/v1/customer/push-devices');
    expect(JSON.parse(registration?.[1]?.body as string)).toEqual({
      token: 'ExpoPushToken[test-device]', platform: 'ANDROID', locale: 'en',
    });
  });

  it('turns off the backend preference and unregisters the current device', async () => {
    await synchronizePushNotifications();
    state.apiRequest.mockClear();

    await setPushNotificationsEnabled(false);

    expect(await loadNotificationPreference()).toBe(false);
    expect(state.apiRequest).toHaveBeenCalledWith('/api/v1/customer/preferences',
      expect.objectContaining({ method: 'PUT', body: expect.stringContaining('false') }));
    expect(state.apiRequest).toHaveBeenCalledWith('/api/v1/customer/push-devices/device-1',
      expect.objectContaining({ method: 'DELETE' }));
  });

  it('keeps demo preferences without requesting an external push token', async () => {
    const notifications = await import('expo-notifications');
    vi.mocked(notifications.getExpoPushTokenAsync).mockClear();
    vi.mocked(notifications.requestPermissionsAsync).mockClear();
    state.extra.environment = 'demo';
    await synchronizePushNotifications();
    expect(notifications.getExpoPushTokenAsync).not.toHaveBeenCalled();
    expect(notifications.requestPermissionsAsync).not.toHaveBeenCalled();
    expect(apiCalls().some(([path]) => path === '/api/v1/customer/push-devices')).toBe(false);
  });

  it('deep-links order and offer notification taps', () => {
    const remove = installNotificationResponseHandler();
    const listener = state.responseListener as (response: any) => void;

    listener({ notification: { request: { content: { data: {
      type: 'ORDER', orderId: 'order-7',
    } } } } });
    listener({ notification: { request: { content: { data: { type: 'OFFER' } } } } });
    remove();

    expect(state.routePush).toHaveBeenNthCalledWith(1, '/orders/order-7');
    expect(state.routePush).toHaveBeenNthCalledWith(2, '/rewards');
    expect(state.removeListener).toHaveBeenCalledOnce();
  });
});
