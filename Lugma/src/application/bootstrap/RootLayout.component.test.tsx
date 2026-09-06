import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { act, render, waitFor } from '@testing-library/react-native';
import type { ReactNode } from 'react';
import { StyleSheet } from 'react-native';

const mockUseFonts = jest.fn<() => [boolean, Error | null]>();
const mockHideAsync = jest.fn<() => Promise<void>>();
let mockLocale: 'ar' | 'en' = 'en';
let mockBootstrapState: 'loading' | 'ready' | 'failed' = 'ready';

jest.mock('expo-router', () => ({
  Stack: () => {
    const React = require('react');
    const { View } = require('react-native');
    return React.createElement(View, { testID: 'router-stack' });
  },
  router: { replace: jest.fn() },
}));
jest.mock('expo-status-bar', () => ({ StatusBar: () => null }));
jest.mock('expo-navigation-bar', () => ({
  NavigationBar: jest.fn(() => null),
}));
jest.mock('expo-splash-screen', () => ({
  preventAutoHideAsync: jest.fn(),
  hideAsync: () => mockHideAsync(),
}));
jest.mock('expo-font', () => ({ useFonts: () => mockUseFonts() }));
jest.mock('@/application/bootstrap/use-bootstrap', () => ({
  useBootstrap: () => mockBootstrapState,
}));
jest.mock('@/application/providers/AppProviders', () => ({
  AppProviders: ({ children }: { children: ReactNode }) => children,
}));
jest.mock('@/shared/api/http', () => ({
  setAuthenticationLostHandler: jest.fn(),
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));

import { RootLayout } from './RootLayout';

describe('RootLayout', () => {
  beforeEach(() => {
    mockHideAsync.mockClear();
    mockHideAsync.mockResolvedValue(undefined);
    mockUseFonts.mockReturnValue([false, null]);
    mockLocale = 'en';
    mockBootstrapState = 'ready';
  });

  it('keeps navigation unmounted while fonts are loading', () => {
    const screen = render(<RootLayout />);
    expect(screen.queryByTestId('router-stack')).toBeNull();
    expect(mockHideAsync).not.toHaveBeenCalled();
  });

  it('keeps navigation unmounted until locale bootstrap completes', () => {
    mockUseFonts.mockReturnValue([true, null]);
    mockBootstrapState = 'loading';
    const screen = render(<RootLayout />);
    expect(screen.queryByTestId('router-stack')).toBeNull();
    expect(mockHideAsync).not.toHaveBeenCalled();
  });

  it('mounts navigation and hides the splash only after fonts load', async () => {
    mockUseFonts.mockReturnValue([true, null]);
    const screen = render(<RootLayout />);
    expect(screen.getByTestId('router-stack')).toBeTruthy();
    await waitFor(() => expect(mockHideAsync).toHaveBeenCalledTimes(1));
  });

  it('hides the native splash if fonts never finish loading', async () => {
    jest.useFakeTimers();
    mockUseFonts.mockReturnValue([false, null]);
    const screen = render(<RootLayout />);
    expect(screen.queryByTestId('router-stack')).toBeNull();
    await act(async () => {
      jest.advanceTimersByTime(2_500);
    });
    expect(screen.getByTestId('router-stack')).toBeTruthy();
    expect(mockHideAsync).toHaveBeenCalled();
    jest.useRealTimers();
  });

  it('enforces LTR only for the English app version', () => {
    mockUseFonts.mockReturnValue([true, null]);
    const english = render(<RootLayout />);
    expect(
      StyleSheet.flatten(english.getByTestId('app-layout-root').props.style),
    ).toMatchObject({ direction: 'ltr' });
    english.unmount();

    mockLocale = 'ar';
    const arabic = render(<RootLayout />);
    expect(
      StyleSheet.flatten(arabic.getByTestId('app-layout-root').props.style)
        .direction,
    ).toBeUndefined();
  });
});
