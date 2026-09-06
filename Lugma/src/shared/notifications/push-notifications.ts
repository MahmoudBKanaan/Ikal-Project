import AsyncStorage from '@react-native-async-storage/async-storage';
import Constants from 'expo-constants';
import * as Notifications from 'expo-notifications';
import { router } from 'expo-router';
import { Platform } from 'react-native';
import { apiRequest, jsonBody } from '@/shared/api/http';
import { loadSession } from '@/shared/auth/session-store';
import { getLocale, type AppLocale } from '@/shared/i18n';

export const NOTIFICATION_PREFERENCE_KEY = 'luqma.notifications.enabled.v1';
const DEVICE_ID_KEY = 'luqma.notifications.device-id.v1';

interface Envelope<T> { success: boolean; data: T }
interface Preferences { notificationsEnabled: boolean; preferredLocale: AppLocale }
interface Device { id: string; platform: 'ANDROID' | 'IOS'; locale: AppLocale; active: boolean }

Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldShowBanner: true,
    shouldShowList: true,
    shouldPlaySound: true,
    shouldSetBadge: false,
  }),
});

export async function loadNotificationPreference(): Promise<boolean> {
  return (await AsyncStorage.getItem(NOTIFICATION_PREFERENCE_KEY)) !== 'false';
}

export async function setPushNotificationsEnabled(enabled: boolean): Promise<void> {
  await AsyncStorage.setItem(NOTIFICATION_PREFERENCE_KEY, String(enabled));
  if (!(await loadSession())) return;
  const locale = getLocale();
  await updateBackendPreference(enabled, locale);
  if (enabled) await registerCurrentDevice(locale);
  else await unregisterCurrentDevice();
}

export async function synchronizePushNotifications(): Promise<void> {
  if (!(await loadSession())) return;
  const locallyEnabled = await loadNotificationPreference();
  const locale = getLocale();
  const response = await apiRequest<Envelope<Preferences>>('/api/v1/customer/preferences');
  const enabled = locallyEnabled && response.data.notificationsEnabled;
  await AsyncStorage.setItem(NOTIFICATION_PREFERENCE_KEY, String(enabled));
  await updateBackendPreference(enabled, locale);
  if (enabled) await registerCurrentDevice(locale);
  else await unregisterCurrentDevice();
}

export async function updatePushNotificationLocale(locale: AppLocale): Promise<void> {
  if (!(await loadSession())) return;
  const enabled = await loadNotificationPreference();
  await updateBackendPreference(enabled, locale);
  if (enabled) await registerCurrentDevice(locale);
}

async function updateBackendPreference(enabled: boolean, locale: AppLocale): Promise<void> {
  await apiRequest<Envelope<Preferences>>('/api/v1/customer/preferences', {
    method: 'PUT',
    ...jsonBody({ notificationsEnabled: enabled, preferredLocale: locale }),
  });
}

async function registerCurrentDevice(locale: AppLocale): Promise<void> {
  if (Constants.expoConfig?.extra?.environment === 'demo') return;
  if (Platform.OS !== 'android' && Platform.OS !== 'ios') return;
  if (Platform.OS === 'android') {
    await Notifications.setNotificationChannelAsync('orders', {
      name: locale === 'ar' ? 'تحديثات الطلبات والعروض' : 'Orders and offers',
      importance: Notifications.AndroidImportance.HIGH,
    });
  }
  const existing = await Notifications.getPermissionsAsync();
  const permission = existing.granted ? existing : await Notifications.requestPermissionsAsync();
  if (!permission.granted) return;
  const projectId = process.env.EXPO_PUBLIC_EAS_PROJECT_ID
    ?? Constants.easConfig?.projectId
    ?? (Constants.expoConfig?.extra?.easProjectId as string | undefined);
  if (!projectId) return;
  const token = (await Notifications.getExpoPushTokenAsync({ projectId })).data;
  const response = await apiRequest<Envelope<Device>>('/api/v1/customer/push-devices', {
    method: 'POST',
    ...jsonBody({
      token,
      platform: Platform.OS === 'ios' ? 'IOS' : 'ANDROID',
      locale,
    }),
  });
  await AsyncStorage.setItem(DEVICE_ID_KEY, response.data.id);
}

export async function unregisterCurrentDevice(): Promise<void> {
  const id = await AsyncStorage.getItem(DEVICE_ID_KEY);
  if (!id || !(await loadSession())) return;
  await apiRequest<void>(`/api/v1/customer/push-devices/${encodeURIComponent(id)}`, {
    method: 'DELETE',
  });
  await AsyncStorage.removeItem(DEVICE_ID_KEY);
}

export function installNotificationResponseHandler(): () => void {
  const navigate = (data: Record<string, unknown> | undefined) => {
    if (data?.type === 'ORDER' && typeof data.orderId === 'string') {
      router.push(`/orders/${data.orderId}`);
    } else if (data?.type === 'OFFER') {
      router.push('/rewards');
    }
  };
  void Notifications.getLastNotificationResponseAsync().then((response) =>
    navigate(response?.notification.request.content.data));
  const subscription = Notifications.addNotificationResponseReceivedListener((response) =>
    navigate(response.notification.request.content.data));
  return () => subscription.remove();
}
