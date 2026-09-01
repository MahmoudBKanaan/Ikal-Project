import { afterEach, jest } from '@jest/globals';
import { cleanup } from '@testing-library/react-native';

afterEach(() => {
  cleanup();
});

jest.mock('expo-localization', () => ({
  getLocales: () => [{ languageCode: 'ar' }],
}));
jest.mock('expo-local-authentication', () => ({
  hasHardwareAsync: jest.fn(async () => false),
  isEnrolledAsync: jest.fn(async () => false),
  authenticateAsync: jest.fn(async () => ({ success: false })),
}));
jest.mock('expo-notifications', () => ({
  AndroidImportance: { HIGH: 4 },
  setNotificationHandler: jest.fn(),
  setNotificationChannelAsync: jest.fn(async () => undefined),
  getPermissionsAsync: jest.fn(async () => ({ granted: false })),
  requestPermissionsAsync: jest.fn(async () => ({ granted: false })),
  getExpoPushTokenAsync: jest.fn(async () => ({ data: 'ExpoPushToken[test]' })),
  getLastNotificationResponseAsync: jest.fn(async () => null),
  addNotificationResponseReceivedListener: jest.fn(() => ({
    remove: jest.fn(),
  })),
}));
// AsyncStorage publishes its official Jest adapter as CommonJS.
jest.mock('@react-native-async-storage/async-storage', () => {
  // eslint-disable-next-line @typescript-eslint/no-require-imports
  return require('@react-native-async-storage/async-storage/jest/async-storage-mock');
});
jest.mock('expo-image', () => {
  // eslint-disable-next-line @typescript-eslint/no-require-imports
  const { Image } = require('react-native');
  return { Image };
});
jest.mock('react-native-maps', () => {
  // The picker behavior is tested through props/events; native map rendering is not
  // available in Jest's React Native host environment.
  // eslint-disable-next-line @typescript-eslint/no-require-imports
  const { View } = require('react-native');
  return {
    __esModule: true,
    default: View,
    Marker: View,
  };
});
// Reanimated 4's published mock initializes native Worklets under jest-expo 57, so the
// component tests use this small deterministic adapter instead.
jest.mock('react-native-reanimated', () => {
  // eslint-disable-next-line @typescript-eslint/no-require-imports
  const { ScrollView, View } = require('react-native');
  return {
    __esModule: true,
    default: { ScrollView, View },
    cancelAnimation: jest.fn(),
    Easing: { linear: (value: number) => value },
    useAnimatedScrollHandler:
      (handler: (event: object) => void) => (event: { nativeEvent?: object }) =>
        handler(event.nativeEvent ?? event),
    useAnimatedStyle: (factory: () => object) => factory(),
    useSharedValue: (value: number) => ({ value }),
    withRepeat: (animation: number) => animation,
    withTiming: (value: number) => value,
  };
});
