import { describe, expect, it, jest } from '@jest/globals';
import { render } from '@testing-library/react-native';
import type { ReactNode } from 'react';

jest.mock('expo-router', () => ({
  Stack: () => {
    const React = require('react');
    const { View } = require('react-native');
    return React.createElement(View, { testID: 'router-stack' });
  },
  router: { replace: jest.fn() },
}));
jest.mock('expo-status-bar', () => ({ StatusBar: () => null }));
jest.mock('expo-splash-screen', () => ({ preventAutoHideAsync: jest.fn(), hideAsync: jest.fn() }));
jest.mock('expo-font', () => ({ useFonts: () => [false, null] }));
jest.mock('@/application/bootstrap/use-bootstrap', () => ({ useBootstrap: () => 'loading' }));
jest.mock('@/application/providers/AppProviders', () => ({ AppProviders: ({ children }: { children: ReactNode }) => children }));
jest.mock('@/shared/api/http', () => ({ setAuthenticationLostHandler: jest.fn() }));

import { RootLayout } from './RootLayout';

describe('RootLayout', () => {
  it('mounts navigation while bootstrap and fonts are still loading', () => {
    const screen = render(<RootLayout />);
    expect(screen.getByTestId('router-stack')).toBeTruthy();
  });
});
